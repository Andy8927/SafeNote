package com.safenote.app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
