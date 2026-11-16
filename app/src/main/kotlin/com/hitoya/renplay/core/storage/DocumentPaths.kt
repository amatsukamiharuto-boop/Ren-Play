package com.hitoya.renplay.core.storage

import java.security.MessageDigest

object GameIds {
    /** ID stabil dari path folder game. */
    fun of(path: String): String =
        MessageDigest.getInstance("SHA-1")
            .digest(path.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(16)
}
