package com.ronit.serveeasyops.features.auth.domain.model

enum class Role { ADMIN, STAFF, CUSTOMER, UNKNOWN }

data class User(val id: String, val name: String, val email: String, val role: Role) {
    val canUseOpsApp: Boolean get() = role == Role.ADMIN || role == Role.STAFF
}

data class Session(val accessToken: String, val expiresAtEpochMillis: Long, val user: User)
