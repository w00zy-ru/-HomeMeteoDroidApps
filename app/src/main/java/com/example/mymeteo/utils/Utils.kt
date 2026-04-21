package com.example.mymeteo.utils

import kotlin.math.ceil
import kotlin.math.floor

fun roundToStep(value: Double, step: Int, roundUp: Boolean): Double {
    return if (roundUp) {
        ceil(value / step) * step
    } else {
        floor(value / step) * step
    }
}

fun String.appHexToByteArray(): ByteArray {
    val data = ByteArray(length / 2)
    for (i in 0 until length step 2) {
        data[i / 2] = ((Character.digit(this[i], 16) shl 4) +
                Character.digit(this[i + 1], 16)).toByte()
    }
    return data
}
