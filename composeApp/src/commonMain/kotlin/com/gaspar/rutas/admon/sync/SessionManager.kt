package com.gaspar.rutas.admon.sync

expect object SessionManager {
    fun getLoggedInGroupId(): String?
    fun setLoggedInGroupId(groupId: String?)
    fun getAdminEmail(): String?
    fun setAdminEmail(email: String?)
    fun getAdminRole(): String?
    fun setAdminRole(role: String?)
    fun getAdminPhone(): String?
    fun setAdminPhone(phone: String?)
    fun getAppGroupId(): String?
    fun setAppGroupId(groupId: String?)
}
