package com.danu.ttfollow

import java.security.MessageDigest
import kotlin.random.Random

object Signer {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
    fun randomDeviceId(): String = (1..19).map { Random.nextInt(0, 10) }.joinToString("")
    fun randomMsToken(): String = (1..107).map { ALPHABET[Random.nextInt(ALPHABET.length)] }.joinToString("")
    fun xBogus(q: String): String {
        val md = MessageDigest.getInstance("MD5").digest(q.toByteArray())
        return md.joinToString("") { "%02x".format(it) }.substring(0, 16)
    }
    fun xGnarly(q: String, b: String, ua: String): String {
        val raw = "$q|$b|$ua".toByteArray()
        val md = MessageDigest.getInstance("SHA-256").digest(raw)
        return md.joinToString("") { ALPHABET[(it.toInt() and 0x3F)].toString() }.take(200)
    }
}
