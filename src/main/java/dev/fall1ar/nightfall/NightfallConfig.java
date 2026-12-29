package dev.fall1ar.nightfall;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Настройки мода, хранятся в {@code config/nightfall.json}.
 * Значения по умолчанию совпадают с docs/DESIGN.md.
 */
public final class NightfallConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "nightfall.json";

    public boolean enabled = true;
    public boolean countOnlyWhenSleeping = false;

    public double hpPerNight = 0.5;
    public double hpCap = 20.0;
    public double damagePerNight = 0.25;
    public double damageCap = 4.0;
    public double speedPerNight = 0.005;
    public double speedCap = 0.15;

    public boolean announceInChat = true;

    public static NightfallConfig load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        if (!Files.exists(path)) {
            NightfallConfig config = new NightfallConfig();
            config.save(path);
            return config;
        }

        try (Reader reader = Files.newBufferedReader(path)) {
            NightfallConfig config = GSON.fromJson(reader, NightfallConfig.class);
            if (config == null) {
                throw new JsonParseException("empty config file");
            }
            config.validate();
            // Перезаписываем файл, чтобы новые поля появились в конфиге игрока.
            config.save(path);
            return config;
        } catch (IOException | JsonParseException e) {
            NightfallMod.LOGGER.error("Не удалось прочитать {}, используются значения по умолчанию", path, e);
            NightfallConfig config = new NightfallConfig();
            config.validate();
            return config;
        }
    }

    /**
     * Приводит коэффициенты к безопасным значениям: отрицательные бонусы
     * запрещены, чтобы мод не ослаблял мобов.
     */
    public void validate() {
        hpPerNight = Math.max(0.0, hpPerNight);
        hpCap = Math.max(0.0, hpCap);
        damagePerNight = Math.max(0.0, damagePerNight);
        damageCap = Math.max(0.0, damageCap);
        speedPerNight = Math.max(0.0, speedPerNight);
        speedCap = Math.max(0.0, speedCap);
    }

    private void save(Path path) {
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            NightfallMod.LOGGER.error("Не удалось сохранить {}", path, e);
        }
    }
}
