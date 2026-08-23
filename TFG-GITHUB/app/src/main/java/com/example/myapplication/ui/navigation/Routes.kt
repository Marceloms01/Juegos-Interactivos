package com.example.myapplication.ui.navigation

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val ADMIN = "admin"
    const val USER_DETAIL = "user/{userId}"

    fun userDetail(userId: Int) = "user/$userId"
}
