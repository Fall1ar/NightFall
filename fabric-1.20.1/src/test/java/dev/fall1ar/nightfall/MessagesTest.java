package dev.fall1ar.nightfall;

import dev.fall1ar.nightfall.i18n.Messages;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessagesTest {
    @Test
    void resolvesExactCodesAndAliases() {
        assertEquals("en_us", Messages.resolveLanguage("en_us"));
        assertEquals("ru_ru", Messages.resolveLanguage("ru_ru"));
        assertEquals("zh_tw", Messages.resolveLanguage("zh_hk"));
        assertEquals("pt_br", Messages.resolveLanguage("pt_pt"));
    }

    @Test
    void resolvesPrefixesAndUnknownFallsBackToEnglish() {
        assertEquals("en_us", Messages.resolveLanguage("en_gb"));
        assertEquals("es_es", Messages.resolveLanguage("es_mx"));
        assertEquals("es_es", Messages.resolveLanguage("es"));
        assertEquals("zh_cn", Messages.resolveLanguage("zh"));
        assertEquals("ja_jp", Messages.resolveLanguage("ja_jp"));
        assertEquals("de_de", Messages.resolveLanguage("de_at"));
        assertEquals("uk_ua", Messages.resolveLanguage("uk_ua"));
        assertEquals("nb_no", Messages.resolveLanguage("no_no"));
        assertEquals("en_us", Messages.resolveLanguage("xx_yy"));
        assertEquals("en_us", Messages.resolveLanguage(""));
        assertEquals("en_us", Messages.resolveLanguage(null));
        assertEquals("en_us", Messages.resolveLanguage("EN-US"));
    }

    @Test
    void formatsInRequestedLanguageWithEnglishFallback() {
        String english = Messages.format("en_us", "nightfall.chat.night", 7);
        assertEquals("Night 7", english);
        String russian = Messages.format("ru_ru", "nightfall.chat.night", 7);
        assertTrue(russian.contains("7"));
        assertFalse(russian.equals(english));
        String unknown = Messages.format("zz_zz", "nightfall.chat.night", 7);
        assertEquals(english, unknown);
        assertEquals("nightfall.no.such.key", Messages.format("en_us", "nightfall.no.such.key"));
        assertEquals("Blood Moon tomorrow", Messages.format("en_us", "nightfall.chat.blood_moon_tomorrow"));
    }

    @Test
    void everySupportedLanguageHasEveryEnglishKey() {
        List<String> keys = Messages.englishKeys();
        assertFalse(keys.isEmpty());
        assertTrue(Messages.languageCount() >= 40);
        for (String language : Messages.supportedLanguages()) {
            for (String key : keys) {
                assertTrue(Messages.hasKey(language, key),
                        "Missing key " + key + " in " + language);
            }
        }
    }

    private static final Pattern SPECIFIER = Pattern.compile("%[0-9.]*[dfs]");

    private static List<String> specifiers(String text) {
        List<String> found = new ArrayList<>();
        Matcher matcher = SPECIFIER.matcher(text);
        while (matcher.find()) {
            found.add(matcher.group());
        }
        return found;
    }

    @Test
    void everyTranslationKeepsEnglishPlaceholders() {
        for (String language : Messages.supportedLanguages()) {
            for (String key : Messages.englishKeys()) {
                String english = Messages.format("en_us", key);
                String translated = Messages.format(language, key);
                assertEquals(specifiers(english), specifiers(translated),
                        "Placeholder mismatch for " + key + " in " + language);
            }
        }
    }

    @Test
    void everyTranslationFormatsWithoutErrors() {
        for (String language : Messages.supportedLanguages()) {
            for (String key : Messages.englishKeys()) {
                List<String> specs = specifiers(Messages.format("en_us", key));
                Object[] args = new Object[specs.size()];
                for (int i = 0; i < specs.size(); i++) {
                    String spec = specs.get(i);
                    char type = spec.charAt(spec.length() - 1);
                    args[i] = switch (type) {
                        case 'd' -> 7;
                        case 'f' -> 2.5;
                        default -> "x";
                    };
                }
                String formatted = Messages.format(language, key, args);
                assertNotNull(formatted);
                assertFalse(formatted.isBlank(), "Blank message for " + key + " in " + language);
                assertFalse(formatted.equals(key), "Untranslated key " + key + " in " + language);
                assertFalse(SPECIFIER.matcher(formatted).find(),
                        "Unformatted placeholder in " + key + " for " + language);
            }
        }
    }
}
