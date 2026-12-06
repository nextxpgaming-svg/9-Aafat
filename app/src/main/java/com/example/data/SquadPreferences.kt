package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.squadDataStore by preferencesDataStore(name = "nine_aafat_prefs")

data class NotificationPreferences(
    val messageAlerts: Boolean = true,
    val callAlerts: Boolean = true,
    val partyInvites: Boolean = true,
    val friendActivity: Boolean = true
)

class SquadPreferences(private val context: Context) {
    private object Keys {
        val MESSAGE_ALERTS = booleanPreferencesKey("message_alerts")
        val CALL_ALERTS = booleanPreferencesKey("call_alerts")
        val PARTY_INVITES = booleanPreferencesKey("party_invites")
        val FRIEND_ACTIVITY = booleanPreferencesKey("friend_activity")
    }

    val notificationPrefs: Flow<NotificationPreferences> = context.squadDataStore.data.map { prefs ->
        NotificationPreferences(
            messageAlerts = prefs[Keys.MESSAGE_ALERTS] ?: true,
            callAlerts = prefs[Keys.CALL_ALERTS] ?: true,
            partyInvites = prefs[Keys.PARTY_INVITES] ?: true,
            friendActivity = prefs[Keys.FRIEND_ACTIVITY] ?: true
        )
    }

    suspend fun setMessageAlerts(enabled: Boolean) {
        context.squadDataStore.edit { it[Keys.MESSAGE_ALERTS] = enabled }
    }

    suspend fun setCallAlerts(enabled: Boolean) {
        context.squadDataStore.edit { it[Keys.CALL_ALERTS] = enabled }
    }

    suspend fun setPartyInvites(enabled: Boolean) {
        context.squadDataStore.edit { it[Keys.PARTY_INVITES] = enabled }
    }

    suspend fun setFriendActivity(enabled: Boolean) {
        context.squadDataStore.edit { it[Keys.FRIEND_ACTIVITY] = enabled }
    }
}
