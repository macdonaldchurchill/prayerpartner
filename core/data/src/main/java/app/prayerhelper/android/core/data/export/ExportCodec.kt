package app.prayerhelper.android.core.data.export

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** The passphrase was wrong, or the file has been damaged or changed. */
class WrongPassphraseException : Exception("Wrong passphrase, or the file is damaged")

/** The file is not a Prayer Partner export. */
class NotAnExportException : Exception("This is not a Prayer Partner export file")

/**
 * The encrypted export file format (plan section 6.4):
 * `"PHX1"`, the key-derivation iteration count, a random 16-byte salt, a random 12-byte nonce,
 * then AES-256-GCM ciphertext. The key comes from the user's passphrase with PBKDF2-HMAC-SHA256
 * (the plan's fallback to Argon2id, which would need an extra library). The header is authenticated,
 * so any change to the file is detected. A passphrase cannot be recovered.
 */
object ExportCodec {
    private val MAGIC = byteArrayOf('P'.code.toByte(), 'H'.code.toByte(), 'X'.code.toByte(), '1'.code.toByte())
    const val DEFAULT_ITERATIONS = 600_000
    const val MIN_PASSPHRASE_LENGTH = 8
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val MAX_ITERATIONS = 5_000_000
    private val random = SecureRandom()

    fun encrypt(plain: ByteArray, passphrase: CharArray, iterations: Int = DEFAULT_ITERATIONS): ByteArray {
        require(passphrase.size >= MIN_PASSPHRASE_LENGTH) { "Passphrase is too short" }
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes)
        val header = ByteArrayOutputStream().also { out ->
            DataOutputStream(out).apply { write(MAGIC); writeInt(iterations); write(salt); write(nonce) }
        }.toByteArray()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, key(passphrase, salt, iterations), GCMParameterSpec(128, nonce))
            updateAAD(header)
        }
        return header + cipher.doFinal(plain)
    }

    fun decrypt(file: ByteArray, passphrase: CharArray): ByteArray {
        val headerSize = MAGIC.size + 4 + SALT_BYTES + NONCE_BYTES
        if (file.size < headerSize + 16 || !file.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) throw NotAnExportException()
        val input = DataInputStream(file.inputStream())
        input.skipBytes(MAGIC.size)
        val iterations = input.readInt()
        if (iterations !in 1..MAX_ITERATIONS) throw NotAnExportException()
        val salt = ByteArray(SALT_BYTES).also(input::readFully)
        val nonce = ByteArray(NONCE_BYTES).also(input::readFully)
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, key(passphrase, salt, iterations), GCMParameterSpec(128, nonce))
                updateAAD(file.copyOfRange(0, headerSize))
            }.doFinal(file, headerSize, file.size - headerSize)
        } catch (_: GeneralSecurityException) {
            throw WrongPassphraseException()
        }
    }

    private fun key(passphrase: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase, salt, iterations, 256)
        try {
            return SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
