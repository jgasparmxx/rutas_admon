package com.gaspar.rutas.admon.sync

import java.io.File
import java.util.Properties

actual object SessionManager {
    private val sessionFile = File(System.getProperty("user.home"), ".rutas_admon/session.properties")

    private fun loadProps(): Properties {
        val props = Properties()
        if (sessionFile.exists()) {
            try {
                sessionFile.inputStream().use { props.load(it) }
            } catch (e: Exception) {
                // ignore
            }
        }
        return props
    }

    private fun saveProps(props: Properties) {
        try {
            if (!sessionFile.parentFile.exists()) {
                sessionFile.parentFile.mkdirs()
            }
            sessionFile.outputStream().use { props.store(it, null) }
        } catch (e: Exception) {
            // ignore
        }
    }

    actual fun getLoggedInGroupId(): String? {
        val props = loadProps()
        return props.getProperty("groupId") ?: props.getProperty("appGroupId")
    }

    actual fun setLoggedInGroupId(groupId: String?) {
        try {
            val props = loadProps()
            if (groupId != null) {
                props.setProperty("groupId", groupId)
            } else {
                props.remove("groupId")
                props.remove("adminEmail")
                props.remove("adminPhone")
                props.remove("adminRole")
            }
            saveProps(props)
        } catch (e: Exception) {
            // ignore
        }
    }

    actual fun getAdminEmail(): String? {
        val props = loadProps()
        return props.getProperty("adminEmail")
    }

    actual fun setAdminEmail(email: String?) {
        val props = loadProps()
        if (email != null) {
            props.setProperty("adminEmail", email)
        } else {
            props.remove("adminEmail")
        }
        saveProps(props)
    }

    actual fun getAdminRole(): String? {
        val props = loadProps()
        return props.getProperty("adminRole")
    }

    actual fun setAdminRole(role: String?) {
        val props = loadProps()
        if (role != null) {
            props.setProperty("adminRole", role)
        } else {
            props.remove("adminRole")
        }
        saveProps(props)
    }

    actual fun getAdminPhone(): String? {
        val props = loadProps()
        return props.getProperty("adminPhone")
    }

    actual fun setAdminPhone(phone: String?) {
        val props = loadProps()
        if (phone != null) {
            props.setProperty("adminPhone", phone)
        } else {
            props.remove("adminPhone")
        }
        saveProps(props)
    }

    actual fun getAppGroupId(): String? {
        val props = loadProps()
        return props.getProperty("appGroupId")
    }

    actual fun setAppGroupId(groupId: String?) {
        val props = loadProps()
        if (groupId != null) {
            props.setProperty("appGroupId", groupId)
        } else {
            props.remove("appGroupId")
        }
        saveProps(props)
    }
}
