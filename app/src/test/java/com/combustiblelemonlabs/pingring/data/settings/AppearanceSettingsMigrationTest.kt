package com.combustiblelemonlabs.pingring.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceSettingsMigrationTest {
    @Test
    fun `legacy dark mode seeds the theme without overriding a chosen theme`() {
        val migrated = AppearanceSettingsMigration.migrate(
            mapOf("dark_mode" to true, "join_wait_timeout_seconds" to 45L)
        )

        assertEquals("DARK", migrated["theme_mode"])
        assertEquals(45_000L, migrated["join_wait_timeout_millis"])
        assertEquals(AppearanceSettingsMigration.CURRENT_VERSION, migrated["settings_version"])
        assertFalse(migrated.containsKey("dark_mode"))
        assertFalse(migrated.containsKey("join_wait_timeout_seconds"))
    }

    @Test
    fun `an explicit modern value wins over the legacy seed`() {
        val migrated = AppearanceSettingsMigration.migrate(
            mapOf("dark_mode" to true, "theme_mode" to "SYSTEM", "settings_version" to 0)
        )

        assertEquals("SYSTEM", migrated["theme_mode"])
        assertFalse(migrated.containsKey("dark_mode"))
    }

    @Test
    fun `a current-version store is left byte-for-byte alone`() {
        val current = mapOf("theme_mode" to "LIGHT", "settings_version" to AppearanceSettingsMigration.CURRENT_VERSION)

        assertEquals(current, AppearanceSettingsMigration.migrate(current))
    }

    @Test
    fun `a future-version store is never downgraded`() {
        val future = mapOf("theme_mode" to "DARK", "settings_version" to AppearanceSettingsMigration.CURRENT_VERSION + 1)

        assertEquals(future, AppearanceSettingsMigration.migrate(future))
        assertTrue(AppearanceSettingsMigration.migrate(emptyMap())["settings_version"] == AppearanceSettingsMigration.CURRENT_VERSION)
    }
}
