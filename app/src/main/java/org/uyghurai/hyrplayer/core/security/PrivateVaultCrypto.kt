package org.uyghurai.hyrplayer.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class PrivateVaultCrypto {

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "hyr_player_vault_aes256_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
        private const val CHUNK_SIZE = 256 * 1024
        private val MAGIC_HEADER = byteArrayOf('H'.code.toByte(), 'Y'.code.toByte(), 'R'.code.toByte(), 'V'.code.toByte(), 1)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    fun encryptStreamToFile(input: InputStream, destFile: File) {
        val key = getOrCreateKey()
        val buffer = ByteArray(CHUNK_SIZE)
        FileOutputStream(destFile).use { out ->
            out.write(MAGIC_HEADER)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, key)
                val iv = cipher.iv
                val encryptedChunk = cipher.doFinal(buffer, 0, read)
                writeInt(out, encryptedChunk.size)
                out.write(iv)
                out.write(encryptedChunk)
            }
        }
    }

    fun decryptFileToFile(encryptedFile: File, destFile: File) {
        val key = getOrCreateKey()
        FileInputStream(encryptedFile).use { input ->
            val header = ByteArray(MAGIC_HEADER.size)
            val readHeader = input.read(header)
            require(readHeader == MAGIC_HEADER.size && header.contentEquals(MAGIC_HEADER)) {
                "Invalid HYR Vault container header"
            }
            FileOutputStream(destFile).use { out ->
                while (true) {
                    val chunkLen = readIntOrEof(input) ?: break
                    require(chunkLen in 1..(CHUNK_SIZE + 64)) { "Corrupted chunk length" }
                    val iv = ByteArray(GCM_IV_LENGTH)
                    readFully(input, iv)
                    val cipherBytes = ByteArray(chunkLen)
                    readFully(input, cipherBytes)
                    val cipher = Cipher.getInstance(TRANSFORMATION)
                    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                    out.write(cipher.doFinal(cipherBytes))
                }
            }
        }
    }

    fun secureDelete(file: File) {
        if (!file.exists()) return
        runCatching {
            val length = file.length().coerceAtMost(4L * 1024L * 1024L)
            val random = SecureRandom()
            val noise = ByteArray(65536)
            FileOutputStream(file).use { out ->
                var remaining = length
                while (remaining > 0) {
                    val toWrite = minOf(remaining, noise.size.toLong()).toInt()
                    random.nextBytes(noise)
                    out.write(noise, 0, toWrite)
                    remaining -= toWrite
                }
            }
        }
        file.delete()
    }

    private fun writeInt(out: FileOutputStream, value: Int) {
        out.write((value ushr 24) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write(value and 0xFF)
    }

    private fun readIntOrEof(input: FileInputStream): Int? {
        val b0 = input.read()
        if (b0 == -1) return null
        val b1 = input.read()
        val b2 = input.read()
        val b3 = input.read()
        if (b1 == -1 || b2 == -1 || b3 == -1) throw IllegalStateException("Unexpected EOF")
        return (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
    }

    private fun readFully(input: FileInputStream, dest: ByteArray) {
        var offset = 0
        while (offset < dest.size) {
            val n = input.read(dest, offset, dest.size - offset)
            if (n <= 0) throw IllegalStateException("Unexpected EOF in vault stream")
            offset += n
        }
    }
}
