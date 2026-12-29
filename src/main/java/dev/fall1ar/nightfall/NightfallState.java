package dev.fall1ar.nightfall;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Состояние мира Nightfall, сохраняется в NBT мира.
 *
 * <p>{@code night} — количество пережитых ночей (растёт на рассвете).
 * До первой ночи значение 0, поэтому ночь в процессе имеет номер
 * {@code night + 1}. Бонусы мобам выдаются по номеру текущей ночи:
 * ночью — {@code night + 1}, днём — последняя пережитая ночь ({@code night}).
 */
public class NightfallState extends SavedData {
    public static final int FORMAT_VERSION = 1;
    public static final int DAY_TICKS = 24000;
    /** Тик заката: с этого момента начинается ночь. */
    public static final int SUNSET_TICK = 12000;

    public static final Codec<NightfallState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("night", 0).forGetter(NightfallState::getNight),
            Codec.BOOL.optionalFieldOf("bloodMoonActive", false).forGetter(NightfallState::isBloodMoonActive),
            Codec.LONG.optionalFieldOf("lastProcessedDay", -1L).forGetter(NightfallState::getLastProcessedDay),
            Codec.LONG.optionalFieldOf("lastAnnouncedDay", -1L).forGetter(NightfallState::getLastAnnouncedDay),
            Codec.BOOL.optionalFieldOf("sleptThisNight", false).forGetter(NightfallState::hasSleptThisNight),
            Codec.INT.optionalFieldOf("configVersion", FORMAT_VERSION).forGetter(NightfallState::getConfigVersion)
    ).apply(instance, NightfallState::new));

    public static final SavedDataType<NightfallState> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(NightfallMod.MOD_ID, "state"),
            NightfallState::new,
            CODEC,
            // Файл всегда пишется текущей версией данных, поэтому тип только
            // формальный — нужен конструктору SavedDataType.
            DataFixTypes.SAVED_DATA_WORLD_CLOCKS
    );

    private int night;
    private boolean bloodMoonActive;
    private long lastProcessedDay = -1L;
    private long lastAnnouncedDay = -1L;
    private boolean sleptThisNight;
    private int configVersion = FORMAT_VERSION;

    public NightfallState() {
    }

    private NightfallState(int night, boolean bloodMoonActive, long lastProcessedDay, long lastAnnouncedDay,
                           boolean sleptThisNight, int configVersion) {
        this.night = Math.max(0, night);
        this.bloodMoonActive = bloodMoonActive;
        this.lastProcessedDay = lastProcessedDay;
        this.lastAnnouncedDay = lastAnnouncedDay;
        this.sleptThisNight = sleptThisNight;
        this.configVersion = configVersion;
    }

    public static NightfallState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** Номер игрового дня по абсолютному времени часов мира. */
    public static long dayIndex(long clockTime) {
        return Math.floorDiv(clockTime, DAY_TICKS);
    }

    /** Идёт ли сейчас ночь (после заката, до рассвета). */
    public static boolean isNightTime(long clockTime) {
        return Math.floorMod(clockTime, DAY_TICKS) >= SUNSET_TICK;
    }

    /** Номер ночи, по которому сейчас считаются бонусы. */
    public int currentNightNumber(long clockTime) {
        return night + (isNightTime(clockTime) ? 1 : 0);
    }

    public int getNight() {
        return night;
    }

    public void incrementNight() {
        night++;
        setDirty();
    }

    /** Сбрасывает счётчик в 0 (команда /nightreset). */
    public void reset(long clockTime) {
        long day = dayIndex(clockTime);
        boolean isNight = isNightTime(clockTime);
        night = 0;
        bloodMoonActive = false;
        sleptThisNight = false;
        lastProcessedDay = day;
        // Если сейчас ночь, закат этого дня уже был; иначе следующий закат
        // должен объявить ночь 1.
        lastAnnouncedDay = isNight ? day : day - 1;
        setDirty();
    }

    /**
     * Устанавливает номер ночи (команда /nightset): текущей, если сейчас ночь,
     * или следующей, если сейчас день.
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

    public int getConfigVersion() {
        return configVersion;
    }
}
