package dev.fall1ar.nightfall.i18n;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IllegalFormatException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side message localization. Language files live in
 * {@code assets/nightfall/lang/<code>.json} inside the mod jar, so the mod can
 * answer each player in their own Minecraft language even when the client does
 * not have Nightfall installed.
 *
 * <p>Resolution order: exact code, known alias, language prefix, English.</p>
 */
public final class Messages {
    public static final String FALLBACK_LANGUAGE = "en_us";
    private static final String LANG_PATH = "/assets/nightfall/lang/";
    private static final Logger LOGGER = LoggerFactory.getLogger("nightfall");
    private static final Type MAP_TYPE = new TypeToken<Map<String, String>>() {
    }.getType();
    private static final Gson GSON = new Gson();

    /** Bundled language codes, ordered so that primary regional variants come first. */
    private static final List<String> SUPPORTED = List.of(
            "en_us", "ru_ru", "uk_ua", "be_by", "es_es", "zh_cn", "zh_tw", "ja_jp", "ko_kr",
            "de_de", "fr_fr", "it_it", "pt_br", "nl_nl", "sv_se", "da_dk", "nb_no", "fi_fi",
            "pl_pl", "cs_cz", "sk_sk", "hu_hu", "ro_ro", "bg_bg", "el_gr", "tr_tr", "ar_sa",
            "he_il", "hi_in", "id_id", "vi_vn", "th_th", "ms_my", "kk_kz", "uz_uz", "ka_ge",
            "fa_ir", "hr_hr", "sr_rs", "lt_lt", "lv_lv", "et_ee", "sl_si"
    );

    /** Preferred file for a bare language prefix. */
    private static final Map<String, String> PREFIX_DEFAULTS = Map.ofEntries(
            Map.entry("en", "en_us"),
            Map.entry("ru", "ru_ru"),
            Map.entry("uk", "uk_ua"),
            Map.entry("be", "be_by"),
            Map.entry("es", "es_es"),
            Map.entry("zh", "zh_cn"),
            Map.entry("ja", "ja_jp"),
            Map.entry("ko", "ko_kr"),
            Map.entry("de", "de_de"),
            Map.entry("fr", "fr_fr"),
            Map.entry("it", "it_it"),
            Map.entry("pt", "pt_br"),
            Map.entry("nl", "nl_nl"),
            Map.entry("sv", "sv_se"),
            Map.entry("da", "da_dk"),
            Map.entry("nb", "nb_no"),
            Map.entry("no", "nb_no"),
            Map.entry("nn", "nb_no"),
            Map.entry("fi", "fi_fi"),
            Map.entry("pl", "pl_pl"),
            Map.entry("cs", "cs_cz"),
            Map.entry("sk", "sk_sk"),
            Map.entry("hu", "hu_hu"),
            Map.entry("ro", "ro_ro"),
            Map.entry("bg", "bg_bg"),
            Map.entry("el", "el_gr"),
            Map.entry("tr", "tr_tr"),
            Map.entry("ar", "ar_sa"),
            Map.entry("he", "he_il"),
            Map.entry("iw", "he_il"),
            Map.entry("hi", "hi_in"),
            Map.entry("id", "id_id"),
            Map.entry("in", "id_id"),
            Map.entry("vi", "vi_vn"),
            Map.entry("th", "th_th"),
            Map.entry("ms", "ms_my"),
            Map.entry("kk", "kk_kz"),
            Map.entry("uz", "uz_uz"),
            Map.entry("ka", "ka_ge"),
            Map.entry("fa", "fa_ir"),
            Map.entry("hr", "hr_hr"),
            Map.entry("sr", "sr_rs"),
            Map.entry("lt", "lt_lt"),
            Map.entry("lv", "lv_lv"),
            Map.entry("et", "et_ee"),
            Map.entry("sl", "sl_si")
    );

    /** Exact regional codes with a special preferred target. */
    private static final Map<String, String> ALIASES = Map.of(
            "zh_hk", "zh_tw",
            "zh_mo", "zh_tw",
            "pt_pt", "pt_br"
    );

    private static final Map<String, Map<String, String>> CACHE = new ConcurrentHashMap<>();

    private Messages() {
    }

    /** All language codes bundled with the mod. */
    public static List<String> supportedLanguages() {
        return SUPPORTED;
    }

    /** Number of bundled languages. */
    public static int languageCount() {
        return SUPPORTED.size();
    }

    /**
     * Maps any Minecraft language code to a bundled language file code.
     * Never returns {@code null}: unknown codes fall back to English.
     */
    public static String resolveLanguage(String requested) {
        if (requested == null) {
            return FALLBACK_LANGUAGE;
        }
        String code = requested.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        if (code.isEmpty()) {
            return FALLBACK_LANGUAGE;
        }
        if (SUPPORTED.contains(code)) {
            return code;
        }
        String alias = ALIASES.get(code);
        if (alias != null) {
            return alias;
        }
        int underscore = code.indexOf('_');
        String prefix = underscore > 0 ? code.substring(0, underscore) : code;
        String preferred = PREFIX_DEFAULTS.get(prefix);
        if (preferred != null) {
            return preferred;
        }
        for (String candidate : SUPPORTED) {
            if (candidate.startsWith(prefix + "_")) {
                return candidate;
            }
        }
        return FALLBACK_LANGUAGE;
    }

    /** Whether a language file contains the given key (after resolution). */
    public static boolean hasKey(String language, String key) {
        return load(resolveLanguage(language)).containsKey(key);
    }

    /**
     * Formats a localized message. Unknown languages and missing keys fall back
     * to English; a malformed pattern falls back to English or the key itself.
     */
    public static String format(String language, String key, Object... args) {
        String resolved = resolveLanguage(language);
        String pattern = load(resolved).get(key);
        if (pattern == null) {
            pattern = load(FALLBACK_LANGUAGE).get(key);
        }
        if (pattern == null) {
            return key;
        }
        if (args == null || args.length == 0) {
            return pattern;
        }
        try {
            return String.format(Locale.ROOT, pattern, args);
        } catch (IllegalFormatException e) {
            String fallback = load(FALLBACK_LANGUAGE).get(key);
            if (fallback != null && !fallback.equals(pattern)) {
                try {
                    return String.format(Locale.ROOT, fallback, args);
                } catch (IllegalFormatException ignored) {
                    // Fall through to the raw key below.
                }
            }
            LOGGER.warn("Invalid format pattern for {} in {}", key, resolved);
            return key;
        }
    }

    private static Map<String, String> load(String code) {
        return CACHE.computeIfAbsent(code, Messages::readResource);
    }

    private static Map<String, String> readResource(String code) {
        String path = LANG_PATH + code + ".json";
        try (InputStream stream = Messages.class.getResourceAsStream(path)) {
            if (stream == null) {
                LOGGER.warn("Missing language file {}", path);
                return Collections.emptyMap();
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                Map<String, String> raw = GSON.fromJson(reader, MAP_TYPE);
                if (raw == null) {
                    return Collections.emptyMap();
                }
                return Collections.unmodifiableMap(new LinkedHashMap<>(raw));
            }
        } catch (Exception e) {
            LOGGER.warn("Could not read language file {}", path, e);
            return Collections.emptyMap();
        }
    }

    /** Utility for tests: keys present in the English file. */
    public static List<String> englishKeys() {
        return new ArrayList<>(load(FALLBACK_LANGUAGE).keySet());
    }
}
