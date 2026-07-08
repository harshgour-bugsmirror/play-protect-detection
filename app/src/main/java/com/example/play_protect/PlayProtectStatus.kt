package com.example.play_protect

data class PlayProtectStatus (
    val isSecure: Boolean,
    val alertMessage: String,
    val threatId: String,
    val groupId: String
)