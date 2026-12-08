package com.example.auth

object AdminAccess {
    const val ADMIN_EMAIL = "ThaBiGGDoGG@Gmail.com"

    fun isAdminEmail(email: String?): Boolean =
        !email.isNullOrBlank() && email.trim().equals(ADMIN_EMAIL, ignoreCase = true)
}
