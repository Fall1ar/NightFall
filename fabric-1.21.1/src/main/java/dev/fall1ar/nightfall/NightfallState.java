package dev.fall1ar.nightfall;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Per-world Nightfall state stored in the overworld's {@code SavedData} (NBT).
 *
 * <p>{@code night} is the number of survived nights (incremented at dawn).
 * Before the first night the value is 0, so the night in progress has number
 * {@code night + 1}. Mobs receive bonuses based on the current night number:
 * at night it is {@code night + 1}, during the day it is the last survived night.
 *
 * <p>This class and its getters form the stable state API exposed through
 * {@link dev.fall1ar.nightfall.api.NightfallApi}.
 */
public class NightfallState extends SavedData {
    public static final int FORMAT_VERSION = 1;
    public static final int DAY_TICKS = 24000;
    /** Sunset tick: the night starts here. */
    public static final int SUNSET_TICK = 12000;

    public static final Codec<NightfallState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("night", 0).forGetter(NightfallState::getNight),
            Codec.INT.optionalFieldOf("bestNight", 0).forGetter(NightfallState::getBestNight),
            Codec.BOOL.optionalFieldOf("bloodMoonActive", false).forGetter(NightfallState::isBloodMoonActive),
            Codec.LONG.optionalFieldOf("lastProcessedDay", -1L).forGetter(NightfallState::getLastProcessedDay),
            Codec.LONG.optionalFieldOf("lastAnnouncedDay", -1L).forGetter(NightfallState::getLastAnnouncedDay),
            Codec.BOOL.optionalFieldOf("sleptThisNight", false).forGetter(NightfallState::hasSleptThisNight),
            Codec.INT.optionalFieldOf("bossKills", 0).forGetter(NightfallState::getBossKills),
            Codec.INT.optionalFieldOf("configVersion", FORMAT_VERSION).forGetter(NightfallState::getConfigVersion)
    ).apply(instance, NightfallState::new));

    public static final SavedData.Factory<NightfallState> TYPE = new SavedData.Factory<>(
            NightfallState::new,
            (tag, registries) -> CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag)
                    .resultOrPartial(NightfallMod.LOGGER::error)
                    .orElseGet(NightfallState::new),
            DataFixTypes.SAVED_DATA_MAP_DATA
    );

    private int night;
    private int bestNight;
    private boolean bloodMoonActive;
    private long lastProcessedDay = -1L;
    private long lastAnnouncedDay = -1L;
    private boolean sleptThisNight;
    private int bossKills;
    private int configVersion = FORMAT_VERSION;

    public NightfallState() {
    }

    private NightfallState(int night, int bestNight, boolean bloodMoonActive, long lastProcessedDay,
                           long lastAnnouncedDay, boolean sleptThisNight, int bossKills, int configVersion) {
        this.night = Math.max(0, night);
        // Saves from before the record existed have bestNight 0; the current
        // streak is at least as high as the counter.
        this.bestNight = Math.max(this.night, bestNight);
        this.bloodMoonActive = bloodMoonActive;
        this.lastProcessedDay = lastProcessedDay;
        this.lastAnnouncedDay = lastAnnouncedDay;
        this.sleptThisNight = sleptThisNight;
        this.bossKills = Math.max(0, bossKills);
        this.configVersion = configVersion;
    }

    /** Returns the state of the given server's overworld, creating it if needed. */
    public static NightfallState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE, "nightfall_state");
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this)
                .resultOrPartial(NightfallMod.LOGGER::error)
                .ifPresent(data -> {
                    if (data instanceof CompoundTag compound) {
                        tag.merge(compound);
                    }
                });
        return tag;
    }

    /** Game day index from the absolute overworld clock time. */
    public static long dayIndex(long clockTime) {
        return Math.floorDiv(clockTime, DAY_TICKS);
    }

    /** Whether it is currently night (after sunset, before dawn). */
    public static boolean isNightTime(long clockTime) {
        return Math.floorMod(clockTime, DAY_TICKS) >= SUNSET_TICK;
    }

    /** Night number used for bonuses right now. */
    public int currentNightNumber(long clockTime) {
        return night + (isNightTime(clockTime) ? 1 : 0);
    }

    /** Number of survived nights. */
    public int getNight() {
        return night;
    }

    /**
     * Advances the survived-night counter by one and updates the world record.
     *
     * @return {@code true} when the counter passed the previous record
     */
    public boolean incrementNight() {
        night++;
        boolean record = night > bestNight;
        if (record) {
            bestNight = night;
        }
        setDirty();
        return record;
    }

    /** Highest night counter this world has ever reached (/nightreset keeps it). */
    public int getBestNight() {
        return bestNight;
    }

    /** Wipes the world record (/nightreset record). */
    public void resetRecord() {
        bestNight = night;
        setDirty();
    }

    /** Resets the counter to 0 (/nightreset). */
    public void reset(long clockTime) {
        long day = dayIndex(clockTime);
        boolean isNight = isNightTime(clockTime);
        night = 0;
        bloodMoonActive = false;
        sleptThisNight = false;
        lastProcessedDay = day;
        // At night this day's sunset already happened; during the day the next
        // sunset must announce night 1.
        lastAnnouncedDay = isNight ? day : day - 1;
        setDirty();
    }

    /**
     * Sets the night number (/nightset): the current night if it is night now,
     * or the next night if it is day.
     */
    public void setNightForCommand(int requestedNight, long clockTime) {
        long day = dayIndex(clockTime);
        boolean isNight = isNightTime(clockTime);
        night = Math.max(0, requestedNight - 1);
        bloodMoonActive = false;
        sleptThisNight = false;
        lastProcessedDay = day;
        lastAnnouncedDay = isNight ? day : day - 1;
        setDirty();
    }

    public boolean isBloodMoonActive() {
        return bloodMoonActive;
    }

    public void setBloodMoonActive(boolean bloodMoonActive) {
        this.bloodMoonActive = bloodMoonActive;
        setDirty();
    }

    public long getLastProcessedDay() {
        return lastProcessedDay;
    }

    public void setLastProcessedDay(long lastProcessedDay) {
        this.lastProcessedDay = lastProcessedDay;
        setDirty();
    }

    public long getLastAnnouncedDay() {
        return lastAnnouncedDay;
    }

    public void setLastAnnouncedDay(long lastAnnouncedDay) {
        this.lastAnnouncedDay = lastAnnouncedDay;
        setDirty();
    }

    public boolean hasSleptThisNight() {
        return sleptThisNight;
    }

    public void setSleptThisNight(boolean sleptThisNight) {
        this.sleptThisNight = sleptThisNight;
        setDirty();
    }

    /** Number of bosses slain in this world. */
    public int getBossKills() {
        return bossKills;
    }

    public void incrementBossKills() {
        bossKills++;
        setDirty();
    }

    public int getConfigVersion() {
        return configVersion;
    }
}
