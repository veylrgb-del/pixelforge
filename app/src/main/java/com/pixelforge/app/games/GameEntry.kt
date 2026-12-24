package com.pixelforge.app.games

data class GameEntry(
    val packageName: String,
    val label: String,
    val manual: Boolean,
    val favorite: Boolean,
    val profile: String
)
