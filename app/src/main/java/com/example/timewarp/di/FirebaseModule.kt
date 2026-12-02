package com.example.timewarp.di

import com.example.timewarp.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.storage.FirebaseStorage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Provides application wide Firebase dependencies for repositories.
 */
@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {
    /**
     * Provides the application-wide Firestore instance.
     *
     * @return the default Firebase Firestore instance.
     */
    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance().apply {
            if (BuildConfig.DEBUG) {
                useEmulator("127.0.0.1", 8080)
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setPersistenceEnabled(false)
                    .build()
            }
        }
    }

    /**
     * Provides the application-wide Firebase Authentication instance.
     *
     * @return the default Firebase Authentication instance.
     */
    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth {
        return FirebaseAuth.getInstance().apply {
            if (BuildConfig.DEBUG) useEmulator("127.0.0.1", 9099)
        }
    }

    /**
     * Provides the application-wide Firebase Storage instance.
     *
     * @return the default Firebase Storage instance.
     */
    @Provides
    @Singleton
    fun provideFirebaseStorage(): FirebaseStorage {
        return FirebaseStorage.getInstance().apply {
            if (BuildConfig.DEBUG) useEmulator("127.0.0.1", 9199)
        }
    }
}