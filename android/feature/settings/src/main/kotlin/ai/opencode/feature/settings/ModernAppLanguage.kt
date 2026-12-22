package ai.opencode.feature.settings

import ai.opencode.core.dependencies.AppContext
import ai.opencode.core.dependencies.dependency
import android.content.Context
import android.os.Build
import java.util.Locale

/**
 * Per-app language via reflection. Deliberately no LocaleManager/LocaleConfig/LocaleList types in
 * any signature: R8 inlines across files, and a check-cast/const-class to an API-33 type would
 * throw NoClassDefFoundError on Android 10 even when guarded by SDK_INT.
 */
internal object ModernAppLanguage {
    private val available = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun client(): AppLanguageClient {
        val context = dependency(AppContext)
        if (!available) return legacyClient(context)
        return AppLanguageClient(
            supported = { supported(context) },
            current = { current(context) },
            systemLocales = { systemLocales(context) },
            set = { locale -> set(context, locale) },
        )
    }

    private fun manager(context: Context): Any? =
        runCatching { context.getSystemService("locale") }.getOrNull()

    private fun supported(context: Context): List<Locale> {
        val list = mutableListOf<Locale>()
        runCatching {
            val config = Class.forName("android.app.LocaleConfig")
                .getConstructor(Context::class.java).newInstance(context)
            val locales = config.javaClass.getMethod("getSupportedLocales").invoke(config)
            if (locales != null) {
                val size = locales.javaClass.getMethod("size").invoke(locales) as Int
                val get = locales.javaClass.getMethod("get", Int::class.javaPrimitiveType)
                for (i in 0 until size) (get.invoke(locales, i) as? Locale)?.let { list.add(it) }
            }
        }
        if (list.isEmpty()) list.addAll(systemLocales(context))
        return list
    }

    private fun localeList(context: Context, name: String): Locale? = runCatching {
        val manager = manager(context) ?: return@runCatching null
        val list = manager.javaClass.getMethod("get" + name).invoke(manager) ?: return@runCatching null
        val size = list.javaClass.getMethod("size").invoke(list) as Int
        if (size == 0) return@runCatching null
        list.javaClass.getMethod("get", Int::class.javaPrimitiveType).invoke(list, 0) as? Locale
    }.getOrNull()

    private fun current(context: Context): Locale? = localeList(context, "ApplicationLocales")

    private fun systemLocales(context: Context): List<Locale> {
        val list = mutableListOf<Locale>()
        runCatching {
            val manager = manager(context) ?: return@runCatching
            val locales = manager.javaClass.getMethod("getSystemLocales").invoke(manager)
            val size = locales.javaClass.getMethod("size").invoke(locales) as Int
            val get = locales.javaClass.getMethod("get", Int::class.javaPrimitiveType)
            for (i in 0 until size) (get.invoke(locales, i) as? Locale)?.let { list.add(it) }
        }
        if (list.isEmpty()) {
            val config = context.resources.configuration
            for (i in 0 until config.locales.size()) list.add(config.locales.get(i))
        }
        if (list.isEmpty()) list.add(Locale.getDefault())
        return list
    }

    private fun set(context: Context, locale: Locale?) {
        runCatching {
            val manager = manager(context) ?: return@runCatching
            val localeListClass = Class.forName("android.os.LocaleList")
            val value = if (locale == null) {
                localeListClass.getMethod("getEmptyLocaleList").invoke(null)
            } else {
                localeListClass.getConstructor(Locale::class.java).newInstance(locale)
            }
            manager.javaClass.getMethod("setApplicationLocales", localeListClass).invoke(manager, value)
        }
    }

    private fun legacyClient(context: Context): AppLanguageClient {
        fun systemLocales(): List<Locale> {
            val list = mutableListOf<Locale>()
            val locales = context.resources.configuration.locales
            for (i in 0 until locales.size()) list.add(locales.get(i))
            if (list.isEmpty()) list.add(Locale.getDefault())
            return list
        }
        return AppLanguageClient(
            supported = ::systemLocales,
            current = { null },
            systemLocales = ::systemLocales,
            set = {},
        )
    }
}
