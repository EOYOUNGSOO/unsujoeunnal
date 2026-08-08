package com.dept.unsujoeunnal.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.tasks.await
import java.io.IOException

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    /**
     * 익명 로그인 uid 보장. 이미 로그인되어 있으면 기존 uid 반환.
     */
    suspend fun ensureAnonymousSignIn(): Result<String> {
        return try {
            val current = auth.currentUser
            if (current != null) {
                return Result.success(current.uid)
            }
            val result = auth.signInAnonymously().await()
            val uid = result.user?.uid
            if (uid.isNullOrBlank()) {
                Result.failure(IllegalStateException("익명 인증에 실패했습니다."))
            } else {
                Result.success(uid)
            }
        } catch (e: FirebaseAuthException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
