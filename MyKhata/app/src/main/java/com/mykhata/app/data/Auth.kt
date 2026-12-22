package com.mykhata.app.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Email + password login with Firebase Authentication (free, no SMS/OTP).
 * If google-services.json was not added, [configured] is false and the whole app runs offline-only.
 */
class AuthManager(private val ctx: Context) {
    data class User(val uid: String, val email: String)

    val configured: Boolean = FirebaseApp.getApps(ctx).isNotEmpty()

    private val prefs = ctx.getSharedPreferences("auth", Context.MODE_PRIVATE)
    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()
    val uid: String? get() = _user.value?.uid

    init {
        if (configured) {
            val auth = FirebaseAuth.getInstance()
            _user.value = auth.currentUser?.toUser()
            auth.addAuthStateListener { _user.value = it.currentUser?.toUser() }
        }
    }

    private fun FirebaseUser.toUser() = User(uid, email ?: "")

    /** Returns an error message, or null on success. */
    suspend fun signIn(email: String, password: String): String? = run {
        if (!configured) return "Cloud login is not set up (see README)"
        try {
            FirebaseAuth.getInstance().signInWithEmailAndPassword(email.trim(), password).await()
            checkOwner()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            friendly(e)
        }
    }

    suspend fun register(email: String, password: String): String? = run {
        if (!configured) return "Cloud login is not set up (see README)"
        try {
            FirebaseAuth.getInstance().createUserWithEmailAndPassword(email.trim(), password).await()
            checkOwner()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            friendly(e)
        }
    }

    suspend fun resetPassword(email: String): String? = run {
        if (!configured) return "Cloud login is not set up (see README)"
        try {
            FirebaseAuth.getInstance().sendPasswordResetEmail(email.trim()).await()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            friendly(e)
        }
    }

    fun signOut() {
        if (configured) FirebaseAuth.getInstance().signOut() // local data is kept on the phone
    }

    /**
     * One phone = one account. If this phone already holds data that belongs to a different account,
     * refuse the login so one person's records are never uploaded into another account.
     */
    private fun checkOwner(): String? {
        val u = FirebaseAuth.getInstance().currentUser ?: return "Sign in failed"
        val owner = prefs.getString("owner_uid", null)
        if (owner != null && owner != u.uid) {
            FirebaseAuth.getInstance().signOut()
            return "This phone already holds data from a different account. Use the original account, " +
                "or export a backup and clear the app's data first."
        }
        prefs.edit().putString("owner_uid", u.uid).apply()
        return null
    }

    private fun friendly(e: Exception): String = when {
        e is FirebaseNetworkException -> "No internet connection. Please try again when online."
        e is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_INVALID_EMAIL" -> "That email address is not valid."
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_USER_NOT_FOUND" -> "Wrong email or password."
            "ERROR_EMAIL_ALREADY_IN_USE" -> "This email is already registered. Please log in."
            "ERROR_WEAK_PASSWORD" -> "Password is too weak. Use at least 6 characters."
            "ERROR_USER_DISABLED" -> "This account has been disabled."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a while and try again."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Email/password sign-in or sign-up is switched off in your Firebase console."
            else -> e.message ?: "Sign in failed"
        }
        else -> e.message ?: "Something went wrong"
    }
}
