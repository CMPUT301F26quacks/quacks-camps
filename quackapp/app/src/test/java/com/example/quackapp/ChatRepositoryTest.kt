package com.example.quackapp

import com.example.quackapp.Controller.ChatRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

/**
 * Tests validation of chat creation and message sending.
 *
 * Supports US 01.14.01 and US 02.12.01.
 */
class ChatRepositoryTest {

    @Test
    fun selfMessagingRejected() {

        var error: Exception? = null

        ChatRepository.getOrCreateChat(
            entrantId = "device1",
            ownerId = "device1",
            deviceId = "device1",
            onSuccess = { fail("Chat should not be created") },
            onFail = { error = it }
        )

        assertEquals(
            "Invalid chat participants",
            error?.message
        )
    }

    @Test
    fun emptyEntrantIdRejected() {

        var error: Exception? = null

        ChatRepository.getOrCreateChat(
            entrantId = "",
            ownerId = "owner1",
            deviceId = "owner1",
            onSuccess = { fail("Chat should not be created") },
            onFail = { error = it }
        )

        assertEquals(
            "Invalid chat participants",
            error?.message
        )
    }

    @Test
    fun emptyOwnerIdRejected() {

        var error: Exception? = null

        ChatRepository.getOrCreateChat(
            entrantId = "entrant1",
            ownerId = "",
            deviceId = "entrant1",
            onSuccess = { fail("Chat should not be created") },
            onFail = { error = it }
        )

        assertEquals(
            "Invalid chat participants",
            error?.message
        )
    }

    @Test
    fun unrelatedUserCannotCreateChat() {

        var error: Exception? = null

        ChatRepository.getOrCreateChat(
            entrantId = "entrant1",
            ownerId = "owner1",
            deviceId = "unrelatedUser",
            onSuccess = { fail("Chat should not be created") },
            onFail = { error = it }
        )

        assertEquals(
            "You are not a participant in this chat",
            error?.message
        )
    }

    @Test
    fun emptyMessageRejected() {

        var error: Exception? = null

        ChatRepository.sendMessage(
            chatId = "chat1",
            senderId = "entrant1",
            message = "",
            onSuccess = { fail("Message should not be sent") },
            onFail = { error = it }
        )

        assertEquals(
            "Message can't be empty",
            error?.message
        )
    }

    @Test
    fun whitespaceMessageRejected() {

        var error: Exception? = null

        ChatRepository.sendMessage(
            chatId = "chat1",
            senderId = "owner1",
            message = "   ",
            onSuccess = { fail("Message should not be sent") },
            onFail = { error = it }
        )

        assertEquals(
            "Message can't be empty",
            error?.message
        )
    }
}