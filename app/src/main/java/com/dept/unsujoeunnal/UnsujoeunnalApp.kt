package com.dept.unsujoeunnal

import android.app.Application
import com.dept.unsujoeunnal.data.repository.AuthRepository
import com.dept.unsujoeunnal.data.repository.BannedWordsRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class UnsujoeunnalApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        instance = this
        val settings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .build()
        FirebaseFirestore.getInstance().firestoreSettings = settings

        // #031: 모든 기기에서 익명 uid 보장 + #032 금칙어 목록 로드
        appScope.launch {
            AuthRepository().ensureAnonymousSignIn()
            BannedWordsRepository().loadIntoFilter(this@UnsujoeunnalApp)
        }
    }

    companion object {
        lateinit var instance: UnsujoeunnalApp
            private set
    }
}
