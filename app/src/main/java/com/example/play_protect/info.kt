package com.example.play_protect

data class info(
    val name: String,
    val installationSource: String? = null,
    val permissions: List<String>,
    val isBlockedOrDisabled: Boolean
)