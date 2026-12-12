package com.geonwoo.budget.data.security

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinHasher {
    private const val ITERATIONS = 100000
    private const val KEY_LENGTH = 256

    fun hash(pin: String, salt: ByteArray): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun newSalt(): ByteArray {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        return salt
    }

    fun encodeSalt(salt: ByteArray): String = Base64.encodeToString(salt, Base64.NO_WRAP)

    fun decodeSalt(s: String): ByteArray = Base64.decode(s, Base64.NO_WRAP)

    fun verify(pin: String, hash: String, salt: ByteArray): Boolean = hash(pin, salt) == hash
}
