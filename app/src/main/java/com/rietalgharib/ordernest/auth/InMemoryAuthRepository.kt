package com.rietalgharib.ordernest.auth

/** Temporary local implementation. Firebase replaces this without changing the UI layer. */
class InMemoryAuthRepository : AuthRepository {
    private val accounts = mutableMapOf<String, String>()

    override var currentUser: AuthUser? = null
        private set

    override suspend fun signUp(email: String, password: String): AuthResult {
        val normalizedEmail = email.trim().lowercase()
        if (accounts.containsKey(normalizedEmail)) {
            return AuthResult.Error("An account already exists for this email.")
        }

        accounts[normalizedEmail] = password
        return AuthResult.Success(
            AuthUser(id = normalizedEmail, email = normalizedEmail).also { currentUser = it },
        )
    }

    override suspend fun signIn(email: String, password: String): AuthResult {
        val normalizedEmail = email.trim().lowercase()
        if (accounts[normalizedEmail] != password) {
            return AuthResult.Error("The email or password is incorrect.")
        }

        return AuthResult.Success(
            AuthUser(id = normalizedEmail, email = normalizedEmail).also { currentUser = it },
        )
    }

    override fun signOut() {
        currentUser = null
    }

    override suspend fun sendPasswordReset(email: String): String? = null
}
