package com.yjorimhdok.pephan.hooks

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.yjorimhdok.pephan.i18n.AppTranslations
import com.yjorimhdok.pephan.lib.KEYS
import org.json.JSONObject

/**
 * Port 1:1 từ: artifacts/pephan/src/hooks/use-language.tsx & language-context.ts
 */
enum class Language(val code: String) {
    Vi("vi"),
    Ede("ede"),
    ;

    companion object {
        fun fromCode(code: String?): Language =
            if (code == "ede") Ede else Vi
    }
}

private const val LANG_KEY = KEYS.language
private const val EDE_OVERRIDES_KEY = "pephan_ede_overrides"

@Stable
class LanguageStateHolder(private val prefs: SharedPreferences) {
    var language: Language by mutableStateOf(
        Language.fromCode(prefs.getString(LANG_KEY, "vi")),
    )
        private set

    var edeOverrides: Map<String, String> by mutableStateOf(loadEdeOverrides())
        private set

    private fun loadEdeOverrides(): Map<String, String> {
        return try {
            val raw = prefs.getString(EDE_OVERRIDES_KEY, null) ?: return emptyMap()
            val obj = JSONObject(raw)
            val map = linkedMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (!obj.isNull(k)) map[k] = obj.optString(k)
            }
            map
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun saveEdeOverrides(map: Map<String, String>) {
        try {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v) }
            prefs.edit().putString(EDE_OVERRIDES_KEY, obj.toString()).apply()
        } catch (_: Throwable) {}
    }

    @JvmName("updateLanguage")
    fun setLanguage(l: Language) {
        language = l
        try {
            prefs.edit().putString(LANG_KEY, l.code).apply()
        } catch (_: Throwable) {}
    }

    fun t(key: String): String {
        if (language == Language.Ede) {
            edeOverrides[key]?.let { return it }
            return AppTranslations.ede[key] ?: AppTranslations.vi[key] ?: key
        }
        return AppTranslations.vi[key] ?: key
    }

    fun setEdeOverride(key: String, value: String) {
        val next = LinkedHashMap(edeOverrides).apply { put(key, value) }
        edeOverrides = next
        saveEdeOverrides(next)
    }

    fun clearEdeOverride(key: String) {
        val next = LinkedHashMap(edeOverrides).apply { remove(key) }
        edeOverrides = next
        saveEdeOverrides(next)
    }

    fun resetAllEdeOverrides() {
        edeOverrides = emptyMap()
        try {
            prefs.edit().remove(EDE_OVERRIDES_KEY).apply()
        } catch (_: Throwable) {}
    }
}

val LocalLanguage = staticCompositionLocalOf<LanguageStateHolder> {
    error("useLanguage must be used inside LanguageProvider")
}

@Composable
fun LanguageProvider(
    state: LanguageStateHolder,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLanguage provides state, content = content)
}

@Composable
fun useLanguage(): LanguageStateHolder = LocalLanguage.current

@Composable
fun useT(): (String) -> String {
    val lang = LocalLanguage.current
    return lang::t
}
