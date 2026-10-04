package com.gaspar.rutas.admon.sync

expect object CryptoUtils {
    fun encrypt(plainText: String): ByteArray
    fun decrypt(combined: ByteArray): String
    fun decryptString(base64Str: String): String
}
