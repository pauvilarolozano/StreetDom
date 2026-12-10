package com.streetdom.frontend.domain.model

enum class PlayerType {
    HUMAN,
    BOT;

    companion object {
        fun fromString(value: String): PlayerType {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
                ?: throw IllegalArgumentException("Unknown player type: $value")
        }
    }
}
