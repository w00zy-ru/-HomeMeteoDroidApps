package com.example.mymeteo.crypto

import com.example.mymeteo.BuildConfig
import com.goterl.lazysodium.LazySodiumAndroid
import com.goterl.lazysodium.SodiumAndroid

object CryptoSodium {
    // LazySodiumAndroid лучше инициализировать через lazy,
    // чтобы не грузить .so библиотеку до реального вызова
    val ls: LazySodiumAndroid by lazy { LazySodiumAndroid(SodiumAndroid()) }
    val publicKey: ByteArray by lazy {
        val hex = BuildConfig.PUBLIC_KEY_HEX.replace("\"", "").trim()
        // Ошибка 'always false' исчезнет, если добавить проверку на пустоту или использовать require
        require(hex.length % 2 == 0)

        ByteArray(hex.length / 2).also { bytes ->
            for (i in bytes.indices) {
                bytes[i] = ((Character.digit(hex[i * 2], 16) shl 4) +
                        Character.digit(hex[i * 2 + 1], 16)).toByte()
            }
        }
    }
}

fun verifyPhpSignature(
    protobufBytes: ByteArray,
    xTimestamp: Long,
    xSignatureHex: String
): Boolean {
    // Декодируем сигнатуру и время из HEX в байты
    val signature = xSignatureHex.hexToByteArray()
    //
    val timestampBytes = xTimestamp.toString().toByteArray(Charsets.UTF_8)
    // 2. Формируем буфер проверки: Сообщение + Timestamp (как на PHP-стороне)
    val verifyBuf = protobufBytes + timestampBytes

    // 3. Верифицируем через Sodium
    return CryptoSodium.ls.cryptoSignVerifyDetached(
        signature,
        verifyBuf,
        verifyBuf.size,
        CryptoSodium.publicKey
    )
}
