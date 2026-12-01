package com.combustiblelemonlabs.pingring.data.session

import android.content.Context

/** SharedPreferences is enough for one small snapshot. Excluded from backup: it carries invite secrets. */
class SharedPreferencesSessionSnapshotStore(context: Context) : SessionSnapshotStore {
    private val preferences = context.applicationContext.getSharedPreferences(
        "pingring_session_snapshot",
        Context.MODE_PRIVATE,
    )

    override fun save(snapshot: SessionSnapshot) {
        preferences.edit().apply {
            SessionSnapshotCodec.encode(snapshot).forEach { (key, value) ->
                when (value) {
                    is String -> putString(key, value)
                    is Boolean -> putBoolean(key, value)
                    is Long -> putLong(key, value)
                    null -> remove(key)
                }
            }
        }.apply()
    }

    override fun load(): SessionSnapshot? = SessionSnapshotCodec.decode(preferences.all)

    override fun clear() = preferences.edit().clear().apply()
}
