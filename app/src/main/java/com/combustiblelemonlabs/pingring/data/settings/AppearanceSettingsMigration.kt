package com.combustiblelemonlabs.pingring.data.settings

/**
 * Versioned, explicit migration of DataStore preferences.
 *
 * DataStore has no built-in schema version, so the version is a preference of
 * its own. A legacy value seeds a modern key only when the user has never
 * written the modern one; a corrupt or future version is never downgraded.
 */
object AppearanceSettingsMigration {
    const val SETTINGS_VERSION_KEY = "settings_version"
    const val CURRENT_VERSION = 1

    private const val LEGACY_DARK_MODE_KEY = "dark_mode"
    private const val LEGACY_JOIN_WAIT_SECONDS_KEY = "join_wait_timeout_seconds"
    private const val THEME_MODE_KEY = "theme_mode"
    private const val JOIN_WAIT_MILLIS_KEY = "join_wait_timeout_millis"

    fun migrate(values: Map<String, Any?>): Map<String, Any?> {
        val version = values[SETTINGS_VERSION_KEY] as? Int ?: 0
        if (version >= CURRENT_VERSION) return values

        val migrated = values.toMutableMap()
        if (version < 1) {
            val darkMode = values[LEGACY_DARK_MODE_KEY] as? Boolean
            if (darkMode != null && !values.containsKey(THEME_MODE_KEY)) {
                migrated[THEME_MODE_KEY] = if (darkMode) "DARK" else "LIGHT"
            }
            val legacySeconds = (values[LEGACY_JOIN_WAIT_SECONDS_KEY] as? Number)?.toLong()
            if (legacySeconds != null && !values.containsKey(JOIN_WAIT_MILLIS_KEY)) {
                migrated[JOIN_WAIT_MILLIS_KEY] = normalizeJoinWaitTimeoutMillis(legacySeconds * 1_000L)
            }
            migrated.remove(LEGACY_DARK_MODE_KEY)
            migrated.remove(LEGACY_JOIN_WAIT_SECONDS_KEY)
        }
        migrated[SETTINGS_VERSION_KEY] = CURRENT_VERSION
        return migrated
    }
}
