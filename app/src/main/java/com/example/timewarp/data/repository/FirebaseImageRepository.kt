package com.example.timewarp.data.repository

import android.net.Uri
import com.example.timewarp.domain.model.Image
import com.example.timewarp.domain.repository.AuthRepository
import com.example.timewarp.domain.repository.ImageRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/*
 * Uploads, reads and deletes campsite and profile photos. The image file itself goes in
 * Firebase Storage; its details (ID, URL, who uploaded it).
 */

/**
 * Firebase-backed implementation of [ImageRepository].
 *
 * Stores image files in Firebase Storage and their details in the Firestore `images`
 * collection.
 *
 * @property firestore Firestore instance used to access image details.
 * @property storage Firebase Storage instance holding the image files.
 * @property authRepository App identity used to record who uploaded each image.
 */
@Singleton
class FirebaseImageRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
    private val authRepository: AuthRepository,
) : ImageRepository {
    private val imagesCollection = firestore.collection("images")

    /**
     * Retrieves a image by its id.
     *
     * @param imageId id of the image document to retrieve.
     * @return the image if the document exists, and `null` otherwise.
     */
    override suspend fun getImage(imageId: String): Image? {
        val document = imagesCollection.document(imageId).get().await()

        return if (document.exists()) {
            document.toObject(Image::class.java)
        } else {
            null
        }
    }

    /**
     * Uploads an image to Firebase Storage and stores its metadata
     * in Firestore.
     *
     * @param uri URI of the image to upload.
     * @return ID of the newly uploaded image.
     * @throws IllegalStateException if no user is signed in
     */
    override suspend fun uploadImage(uri: Uri): Image? {
        val userId = authRepository.getUserId()
            ?: throw IllegalStateException("User must be authenticated.")

        val imageId = UUID.randomUUID().toString()
        val storagePath = "images/$imageId"

        val storageReference = storage.reference.child(storagePath)

        // Upload image bytes.
        storageReference.putFile(uri).await()

        try {
            // Retrieve download URL.
            val downloadUrl = storageReference.downloadUrl.await().toString()

            // Create Firestore metadata.
            val image = Image(
                uploadingUserId = userId,
                imageId = imageId,
                url = downloadUrl,
                storagePath = storagePath
            )

            // Add image to collection se we have metadata
            imagesCollection.document(imageId).set(image).await()

            // Return the image
            return image
        } catch (e: Exception) {
            return null
        }
    }

    /**
     * Deletes an image from Firebase Storage and Firestore.
     *
     * @param imageId ID of the image to delete.
     * @return Whether the image existed and was deleted.
     */
    override suspend fun deleteImage(imageId: String): Boolean {
        val image = getImage(imageId) ?: return false

        if (image.storagePath.isNotBlank()) {
            runCatching {
                storage.reference.child(image.storagePath).delete().await()
            }
        }
        imagesCollection.document(imageId).delete().await()

        return true
    }

    /**
     * This function streams all the image documents and reemits them when the collection changes
     */
    override fun observeImages(): Flow<List<Image>> = callbackFlow {
        val listener = imagesCollection.addSnapshotListener {
            snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(
              snapshot?.documents.orEmpty().mapNotNull {
                  it.toObject(Image::class.java)?.copy(imageId = it.id)
              }
            )
        }
        awaitClose{listener.remove()}
    }
}
