package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.Message
import com.example.timewarp.domain.repository.MessageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/*
 * In-memory MessageRepository for instrumented tests. Tests add messages with
 * addMessage and reset with clear. Every observe function updates live whenever a
 * message is added, just like the Firestore listeners.
 */

/**
 * Fake implementation of [MessageRepository].
 *
 * Stores and retrieves messages from a `messages` collection, in memory.
 */
@Singleton
class FakeMessageRepository @Inject constructor() : MessageRepository {
    private val messages = MutableStateFlow<Map<String, Message>>(emptyMap())
    private var nextMessageId = 0

    /**
     * Observes the conversation between two users, both ways, oldest message first.
     *
     * @param fromUserId identifier of one user.
     * @param toUserId identifier of the other user.
     * @return flow of every message between the two users.
     */
    override suspend fun observeCorrespondence(fromUserId: String, toUserId: String): Flow<List<Message>?> = messages.map { stored ->
        stored.values
            .filter { message ->
                (message.fromUserId == fromUserId && message.toUserId == toUserId) ||
                    (message.fromUserId == toUserId && message.toUserId == fromUserId)
            }
            .sortedBy { it.timestamp }
    }

    /**
     * Observes the latest message from each conversation partner, newest first.
     *
     * @param userId identifier of the user whose conversations to list.
     * @return flow of one message per conversation partner.
     */
    override suspend fun observeLatestMessages(userId: String): Flow<List<Message>?> =
        messages.map { stored ->
            stored.values
                .filter { it.fromUserId == userId || it.toUserId == userId }
                .groupBy { message ->
                    if (message.fromUserId == userId) message.toUserId else message.fromUserId
                }
                .filterKeys { it.isNotBlank() && it != userId }
                .values
                .mapNotNull { it.maxByOrNull(Message::timestamp) }
                .sortedByDescending(Message::timestamp)
        }

    /**
     * Observes every stored message, ordered by timestamp.
     */
    override suspend fun observeAllMessages(): Flow<List<Message>?> =
        messages.map { stored ->
            stored.values.sortedBy(Message::timestamp)
        }

    /**
     * Observes messages sent by a user, oldest first.
     *
     * @param fromUserId identifier of the sender.
     * @return flow of messages sent by the user.
     */
    override suspend fun observeOutgoingMessages(fromUserId: String): Flow<List<Message>?> =
        messages.map { stored ->
            stored.values
                .filter { it.fromUserId == fromUserId }
                .sortedBy(Message::timestamp)
        }

    /**
     * Observes messages received by a user, oldest first.
     *
     * @param toUserId identifier of the recipient.
     * @return flow of messages received by the user.
     */
    override suspend fun observeIncomingMessages(toUserId: String): Flow<List<Message>?> =
        messages.map { stored ->
            stored.values
                .filter { it.toUserId == toUserId }
                .sortedBy(Message::timestamp)
        }

    /**
     * Stores a new message with a generated ID, like Firestore's add().
     *
     * @param message message to send.
     */
    override suspend fun sendMessage(message: Message) {
        addMessage(message)
    }

    /**
     * Retrieves a message by its generated ID.
     *
     * @param messageId ID of the message, e.g. "fake-message-0".
     * @return the message, or `null` when it does not exist.
     */
    override suspend fun getMessage(messageId: String): Message? = messages.value[messageId]

    /**
     * Adds a message synchronously for test setup, with a generated ID.
     *
     * @param message message to add.
     */
    fun addMessage(message: Message) {
        val messageId = "fake-message-${nextMessageId++}"
        messages.value = messages.value + (messageId to message)
    }

    /**
     * Removes all messages and restarts the generated IDs from "fake-message-0".
     */
    fun clear() {
        messages.value = emptyMap()
        nextMessageId = 0
    }
}
