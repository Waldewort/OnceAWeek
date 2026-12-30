package com.example.security

import android.util.Base64
import org.json.JSONObject
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class FriendshipCodePayload(
    val groupId: String,
    val groupName: String,
    val inviteToken: String,
    val hostEndpoint: String
)

object CryptoUtils {
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private val secureRandom = SecureRandom()
    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generateRandomBytes(length: Int = 32): ByteArray =
        ByteArray(length).also { secureRandom.nextBytes(it) }

    fun generateGroupKeyBase64(): String =
        Base64.encodeToString(generateRandomBytes(32), Base64.NO_WRAP)

    fun generateToken(length: Int = 24): String =
        Base64.encodeToString(generateRandomBytes(length), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    fun generateShortId(prefix: String = "id"): String =
        "${prefix}_${generateToken(10)}"

    fun generateDeviceId(): String =
        "dev_" + generateRandomBytes(8).joinToString("") { "%02x".format(it) }

    fun generateVerificationCode(groupId: String, deviceId: String, inviteToken: String): String {
        val hash = sha256Bytes("$groupId|$deviceId|$inviteToken".toByteArray(Charsets.UTF_8))
        return buildString(6) {
            for (i in 0 until 6) {
                val idx = (hash[i].toInt() and 0xFF) % CODE_ALPHABET.length
                append(CODE_ALPHABET[idx])
                if (i == 2) append('-')
            }
        }
    }

    fun generateFriendshipCode(payload: FriendshipCodePayload): String {
        val json = JSONObject().apply {
            put("g", payload.groupId)
            put("n", payload.groupName)
            put("t", payload.inviteToken)
            put("h", payload.hostEndpoint)
        }.toString()
        val encoded = Base64.encodeToString(json.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return "OAW1-$encoded"
    }

    fun buildInviteLink(friendshipCode: String): String {
        val clean = friendshipCode.trim()
        return "onceaweek://join?code=${java.net.URLEncoder.encode(clean, "UTF-8")}"
    }

    fun buildInviteLabel(groupName: String): String =
        "Drücke hier, um meiner Gruppe „$groupName“ auf OnceAWeek beizutreten!"

    fun buildInviteShareText(groupName: String, friendshipCode: String): String {
        val link = buildInviteLink(friendshipCode)
        return "${buildInviteLabel(groupName)}\n$link"
    }

    fun buildInviteShareHtml(groupName: String, friendshipCode: String): String {
        val link = buildInviteLink(friendshipCode)
        val escapedLabel = android.text.TextUtils.htmlEncode(buildInviteLabel(groupName))
        val escapedLink = android.text.TextUtils.htmlEncode(link)
        return "<a href=\"$escapedLink\">$escapedLabel</a>"
    }

    fun extractFriendshipCode(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        val decoded = runCatching {
            if (trimmed.contains("%")) java.net.URLDecoder.decode(trimmed, "UTF-8") else trimmed
        }.getOrDefault(trimmed)
        val match = Regex("OAW1-[A-Za-z0-9_-]+").find(decoded)
        return match?.value
    }

    fun parseFriendshipCode(raw: String): FriendshipCodePayload? {
        val code = extractFriendshipCode(raw) ?: return null
        val body = code.removePrefix("OAW1-")
        return runCatching {
            val decoded = String(Base64.decode(body, Base64.URL_SAFE or Base64.NO_PADDING), Charsets.UTF_8)
            val json = JSONObject(decoded)
            val groupId = json.optString("g")
            val groupName = json.optString("n")
            val token = json.optString("t")
            val host = json.optString("h")
            if (groupId.isBlank() || token.isBlank()) null
            else FriendshipCodePayload(
                groupId = groupId,
                groupName = groupName.ifBlank { "Neue Gruppe" },
                inviteToken = token,
                hostEndpoint = host
            )
        }.getOrNull()
    }

    fun generateRsaKeyPairBase64(): Pair<String, String> {
        val gen = KeyPairGenerator.getInstance("RSA")
        gen.initialize(2048, secureRandom)
        val kp = gen.generateKeyPair()
        val pub = Base64.encodeToString(kp.public.encoded, Base64.NO_WRAP)
        val priv = Base64.encodeToString(kp.private.encoded, Base64.NO_WRAP)
        return pub to priv
    }

    fun encryptWithPublicKey(data: ByteArray, publicKeyBase64: String): String {
        val pubBytes = Base64.decode(publicKeyBase64, Base64.NO_WRAP)
        val keySpec = X509EncodedKeySpec(pubBytes)
        val publicKey: PublicKey = KeyFactory.getInstance("RSA").generatePublic(keySpec)
        val cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, publicKey)
        return Base64.encodeToString(cipher.doFinal(data), Base64.NO_WRAP)
    }

    fun decryptWithPrivateKey(encryptedBase64: String, privateKeyBase64: String): ByteArray {
        val privBytes = Base64.decode(privateKeyBase64, Base64.NO_WRAP)
        val keySpec = PKCS8EncodedKeySpec(privBytes)
        val privateKey: PrivateKey = KeyFactory.getInstance("RSA").generatePrivate(keySpec)
        val cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
        cipher.init(Cipher.DECRYPT_MODE, privateKey)
        return cipher.doFinal(Base64.decode(encryptedBase64, Base64.NO_WRAP))
    }

    fun encryptAesGcm(plainBytes: ByteArray, keyBase64: String): ByteArray {
        val keyBytes = Base64.decode(keyBase64, Base64.NO_WRAP)
        val iv = generateRandomBytes(GCM_IV_BYTES)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherText = cipher.doFinal(plainBytes)
        return ByteArray(iv.size + cipherText.size).also { out ->
            System.arraycopy(iv, 0, out, 0, iv.size)
            System.arraycopy(cipherText, 0, out, iv.size, cipherText.size)
        }
    }

    fun decryptAesGcm(payload: ByteArray, keyBase64: String): ByteArray {
        require(payload.size > GCM_IV_BYTES) { "Encrypted payload too short" }
        val keyBytes = Base64.decode(keyBase64, Base64.NO_WRAP)
        val iv = payload.copyOfRange(0, GCM_IV_BYTES)
        val cipherText = payload.copyOfRange(GCM_IV_BYTES, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherText)
    }

    fun encryptString(text: String, keyBase64: String): String =
        Base64.encodeToString(encryptAesGcm(text.toByteArray(Charsets.UTF_8), keyBase64), Base64.NO_WRAP)

    fun decryptString(encoded: String, keyBase64: String): String =
        String(decryptAesGcm(Base64.decode(encoded, Base64.NO_WRAP), keyBase64), Charsets.UTF_8)

    fun computeHmacHex(data: String, keyBase64: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        val keyBytes = Base64.decode(keyBase64, Base64.NO_WRAP)
        mac.init(SecretKeySpec(keyBytes, "HmacSHA256"))
        return mac.doFinal(data.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        return MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
    }

    fun sha256Bytes(bytes: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(bytes)

    fun sha256Hex(bytes: ByteArray): String =
        sha256Bytes(bytes).joinToString("") { "%02x".format(it) }

    fun isValidHostPort(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return false
        val cleaned = trimmed.removePrefix("http://").removePrefix("https://").substringBefore("/")
        val host = cleaned.substringBeforeLast(":", missingDelimiterValue = cleaned)
        if (host.isBlank()) return false
        val validHost = host.matches(Regex("^[a-zA-Z0-9._-]+$"))
        if (!validHost) return false
        if (cleaned.contains(":")) {
            val port = cleaned.substringAfterLast(":").toIntOrNull() ?: return false
            if (port !in 1..65535) return false
        }
        return true
    }

    fun normalizeHostPort(input: String, defaultPort: Int = 8421): String {
        val cleaned = input.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
        return if (cleaned.contains(":")) cleaned else "$cleaned:$defaultPort"
    }
}
