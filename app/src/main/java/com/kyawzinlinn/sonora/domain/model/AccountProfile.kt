package com.kyawzinlinn.sonora.domain.model

/** The signed-in YouTube Music account as YouTube describes it. */
data class AccountProfile(
    val name: String?,
    val handle: String?,
    val avatarUrl: String?,
)
