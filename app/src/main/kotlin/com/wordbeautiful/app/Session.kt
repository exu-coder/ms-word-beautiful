package com.wordbeautiful.app

object Session {
    var user: AuthUser? = null
    fun isLoggedIn() = user != null
    fun token() = user?.accessToken
    fun userId() = user?.id
    fun clear() { user = null }
}