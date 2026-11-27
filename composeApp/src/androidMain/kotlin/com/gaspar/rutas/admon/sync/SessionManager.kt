package com.gaspar.rutas.admon.sync

import android.content.Context
import com.gaspar.rutas.admon.MainActivity

actual object SessionManager {
    private val sharedPrefs by lazy {
        MainActivity.appContext.getSharedPreferences("rutas_admon_prefs", Context.MODE_PRIVATE)
    }

    actual fun getLoggedInGroupId(): String? {
        return sharedPrefs.getString("groupId", null) ?: sharedPrefs.getString("appGroupId", null)
    }

    actual fun setLoggedInGroupId(groupId: String?) {
        if (groupId != null) {
            sharedPrefs.edit().putString("groupId", groupId).apply()
        } else {
            sharedPrefs.edit()
                .remove("groupId")
                .remove("adminEmail")
                .remove("adminPhone")
                .remove("adminRole")
                .apply()
        }
    }

    actual fun getAdminEmail(): String? {
        return sharedPrefs.getString("adminEmail", null)
    }

    actual fun setAdminEmail(email: String?) {
        sharedPrefs.edit().putString("adminEmail", email).apply()
    }

    actual fun getAdminRole(): String? {
        return sharedPrefs.getString("adminRole", null)
    }

    actual fun setAdminRole(role: String?) {
        sharedPrefs.edit().putString("adminRole", role).apply()
    }

    actual fun getAdminPhone(): String? {
        return sharedPrefs.getString("adminPhone", null)
    }

    actual fun setAdminPhone(phone: String?) {
        sharedPrefs.edit().putString("adminPhone", phone).apply()
    }

    actual fun getAppGroupId(): String? {
        return sharedPrefs.getString("appGroupId", null)
    }

    actual fun setAppGroupId(groupId: String?) {
        if (groupId != null) {
            sharedPrefs.edit().putString("appGroupId", groupId).apply()
        } else {
            sharedPrefs.edit().remove("appGroupId").apply()
        }
    }
}
