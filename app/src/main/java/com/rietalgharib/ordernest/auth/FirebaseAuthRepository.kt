package com.rietalgharib.ordernest.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository(
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance(),
) : AuthRepository {
    override val currentUser: AuthUser?
        get() = firebaseAuth.currentUser?.toAuthUser()

    override suspend fun signUp(email: String, password: String): AuthResult = runCatching {
        val result = firebaseAuth
            .createUserWithEmailAndPassword(email.trim(), password)
            .await()
        result.user?.toAuthUser() ?: error("Firebase did not return the new account.")
    }.fold(
        onSuccess = AuthResult::Success,
        onFailure = { AuthResult.Error(it.toFriendlyMessage()) },
    )

    override suspend fun signIn(email: String, password: String): AuthResult = runCatching {
        val result = firebaseAuth
            .signInWithEmailAndPassword(email.trim(), password)
            .await()
        result.user?.toAuthUser() ?: error("Firebase did not return the signed-in account.")
    }.fold(
        onSuccess = AuthResult::Success,
        onFailure = { AuthResult.Error(it.toFriendlyMessage()) },
    )

    override suspend fun sendPasswordReset(email: String): String? = runCatching {
        firebaseAuth.sendPasswordResetEmail(email.trim()).await()
    }.exceptionOrNull()?.toFriendlyMessage()

    override fun signOut() = firebaseAuth.signOut()

    private fun FirebaseUser.toAuthUser() = AuthUser(
        id = uid,
        email = email.orEmpty(),
    )

    private fun Throwable.toFriendlyMessage(): String = localizedMessage
        ?.takeIf { it.isNotBlank() }
        ?: "We couldn't reach Firebase. Please try again."
}
