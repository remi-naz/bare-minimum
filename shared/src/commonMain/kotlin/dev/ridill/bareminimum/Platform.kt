package dev.ridill.bareminimum

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
