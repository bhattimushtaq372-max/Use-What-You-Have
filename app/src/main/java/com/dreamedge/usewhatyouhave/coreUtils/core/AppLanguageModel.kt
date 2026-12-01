package com.dreamedge.usewhatyouhave.coreUtils.core

/**
 * The languages the app ships strings for. Every entry here has a matching `values-*`
 * folder — a language in this list without strings would show the picker one thing and the
 * app another, so the three places that have to agree are this enum, `res/xml/locale_config.xml`
 * and `androidResources.localeFilters` in `app/build.gradle.kts`.
 *
 * [languageAbbr] is the *resource qualifier*, not the modern ISO code, for the two languages
 * where they differ: Hebrew is `iw` and Indonesian is `in`. Android canonicalises both to the
 * legacy form, so using `he`/`id` here would resolve to English at runtime.
 *
 * No flag images: a flag is a country, not a language — Arabic, Persian, French, Portuguese
 * and Spanish are each spoken across many. The design's rows use the script's own letters
 * instead, which is what [badge] is.
 */
enum class AppLanguageModel(
    /** English name, for the second line and for anything that has to be searchable. */
    val languageName: String,
    val languageAbbr: String,
    /** The language's name written in its own script — the row's primary line. */
    val languageDes: String,
    /** One or two letters of the language's own script, for the row's tile. */
    val badge: String,
) {
    English("English", "en", "English", "EN"),
    Afrikaans("Afrikaans", "af", "Afrikaans", "AF"),
    Arabic("Arabic", "ar", "العربية", "ع"),
    Bengali("Bengali", "bn", "বাংলা", "বাং"),
    Chinese("Chinese", "zh", "中文", "中"),
    Czech("Czech", "cs", "Čeština", "CS"),
    Dutch("Dutch", "nl", "Nederlands", "NL"),
    Filipino("Filipino", "fil", "Filipino", "FIL"),
    French("French", "fr", "Français", "FR"),
    German("German", "de", "Deutsch", "DE"),
    Hebrew("Hebrew", "iw", "עברית", "ע"),
    Hindi("Hindi", "hi", "हिंदी", "हिं"),
    Indonesian("Indonesian", "in", "Indonesia", "ID"),
    Italian("Italian", "it", "Italiano", "IT"),
    Japanese("Japanese", "ja", "日本語", "日"),
    Korean("Korean", "ko", "한국어", "한"),
    Latvian("Latvian", "lv", "Latviešu", "LV"),
    Malay("Malay", "ms", "Melayu", "MS"),
    Persian("Persian", "fa", "فارسی", "فا"),
    Portuguese("Portuguese", "pt", "Português", "PT"),
    Romanian("Romanian", "ro", "Română", "RO"),
    Russian("Russian", "ru", "Русский", "RU"),
    Spanish("Spanish", "es", "Español", "ES"),
    Swedish("Swedish", "sv", "Svenska", "SV"),
    Tamil("Tamil", "ta", "தமிழ்", "த"),
    Thai("Thai", "th", "ไทย", "ไท"),
    Turkish("Turkish", "tr", "Türkçe", "TR"),
    Ukrainian("Ukrainian", "uk", "Українська", "UK"),
    Urdu("Urdu", "ur", "اردو", "اردو"),
    Vietnamese("Vietnamese", "vi", "Tiếng Việt", "VI"),
    ;

    /** RTL scripts, so the picker can preview the direction it is about to switch to. */
    val isRtl: Boolean
        get() = this == Arabic || this == Hebrew || this == Persian || this == Urdu

    companion object {
        val DEFAULT = English

        fun byCode(code: String): AppLanguageModel? =
            entries.firstOrNull { it.languageAbbr == code }
    }
}
