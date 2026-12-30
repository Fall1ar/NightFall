package dev.fall1ar.nightfall;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.fall1ar.nightfall.i18n.Messages;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdvancementsTest {
    private static final List<String> PATHS = List.of(
            "survive_10_nights", "survive_blood_moon", "kill_herald", "reach_night_50");

    private static JsonObject load(String path) {
        String resource = "/data/nightfall/advancements/" + path + ".json";
        InputStream stream = AdvancementsTest.class.getResourceAsStream(resource);
        assertNotNull(stream, "Missing advancement file " + resource);
        return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void advancementIdsMatchDataFiles() {
        assertEquals("nightfall:survive_10_nights", Advancements.SURVIVE_10_NIGHTS.toString());
        assertEquals("nightfall:survive_blood_moon", Advancements.SURVIVE_BLOOD_MOON.toString());
        assertEquals("nightfall:kill_herald", Advancements.KILL_HERALD.toString());
        assertEquals("nightfall:reach_night_50", Advancements.REACH_NIGHT_50.toString());
        for (String path : PATHS) {
            assertNotNull(load(path));
        }
    }

    @Test
    void everyAdvancementUsesImpossibleTriggerAndHasDisplay() {
        for (String path : PATHS) {
            JsonObject json = load(path);
            JsonObject criteria = json.getAsJsonObject("criteria");
            assertTrue(criteria.has("impossible"), path + " needs an impossible criterion");
            assertEquals("minecraft:impossible",
                    criteria.getAsJsonObject("impossible").get("trigger").getAsString());
            JsonObject display = json.getAsJsonObject("display");
            assertNotNull(display, path + " needs a display");
            assertTrue(display.getAsJsonObject("icon").has("item"), path + " needs an icon");
            assertTrue(display.getAsJsonObject("title").has("translate"), path + " title must be a translation key");
            assertTrue(display.getAsJsonObject("description").has("translate"),
                    path + " description must be a translation key");
        }
    }

    @Test
    void parentsPointToExistingNightfallAdvancements() {
        for (String path : PATHS) {
            JsonObject json = load(path);
            if (!json.has("parent")) {
                continue;
            }
            String parent = json.get("parent").getAsString();
            assertTrue(parent.startsWith("nightfall:"), "Unexpected parent " + parent);
            assertTrue(PATHS.contains(parent.substring("nightfall:".length())),
                    "Missing parent advancement " + parent);
        }
    }

    @Test
    void advancementTranslationsExistInEveryLanguage() {
        for (String path : PATHS) {
            JsonObject display = load(path).getAsJsonObject("display");
            String titleKey = display.getAsJsonObject("title").get("translate").getAsString();
            String descriptionKey = display.getAsJsonObject("description").get("translate").getAsString();
            for (String language : Messages.supportedLanguages()) {
                assertTrue(Messages.hasKey(language, titleKey), "Missing " + titleKey + " in " + language);
                assertTrue(Messages.hasKey(language, descriptionKey),
                        "Missing " + descriptionKey + " in " + language);
            }
        }
    }
}
