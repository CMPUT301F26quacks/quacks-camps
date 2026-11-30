package com.example.quackapp.View.User

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.quackapp.Controller.ChatRepository
import com.example.quackapp.Controller.DeviceIdGetter
import com.example.quackapp.Controller.UserRepository
import com.example.quackapp.Model.Chat
import com.example.quackapp.Model.Message
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat

/**
 * A Chat room between an Entrant and an Owner
 *
 * Shows sent messages from both users and allows users to send messages
 *
 * @param chatId ID of the chat that is going to be shown
 * @param navController used to pop back to the previous screen
 */
@Composable
fun UserChat(
    chatId: String,
    navController: NavController
) {
    var deviceId by remember { mutableStateOf<String?>(null) }

    var chat by remember(chatId) { mutableStateOf<Chat?>(null) }

    var name by remember(chatId) { mutableStateOf("") }

    var messages by remember(chatId) { mutableStateOf<List<Message>>(emptyList()) }

    var messageText by remember(chatId) { mutableStateOf("") }

    var selectedImageUri by remember(chatId) { mutableStateOf<Uri?>(null) }

    var isSending by remember(chatId) { mutableStateOf(false) }

    var errorMessage by remember(chatId) { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->

        if (uri != null && !isSending) {
            selectedImageUri = uri
        }
    }

    //Get Device ID
    LaunchedEffect(Unit) {
        DeviceIdGetter.getDeviceId(
            onSuccess = { id -> deviceId = id },
            onFail = { exception ->
                errorMessage = exception.message ?: "Can't find device ID"
            }
        )
    }

    //Get the correct chat from the database
    DisposableEffect(deviceId, chatId) {
        val listener = deviceId?.let { id ->
            ChatRepository.listenForChats(
                deviceId = id,
                onResult = { result -> chat = result.find { it.chatId == chatId } },
                onFail = { exception ->
                    errorMessage = exception.message ?: "Can't load chat"
                }
            )
        }

        onDispose { listener?.remove() }
    }

    //Get all the messages for that chat
    DisposableEffect(deviceId, chatId) {
        var listener: ListenerRegistration? = null
        var disposed = false

        deviceId?.let { id ->
            ChatRepository.listenForMessages(
                chatId = chatId,
                deviceId = id,
                onResult = { result -> messages = result },
                onListening = { registration ->
                    if (disposed) registration.remove() else listener = registration
                },
                onFail = { exception ->
                    errorMessage = exception.message ?: "Can't load messages"
                }
            )
        }

        onDispose {
            disposed = true
            listener?.remove()
        }
    }

    //Identify which ID is the ID of the other user in chat
    val otherUserId = chat?.let {
        if (deviceId == it.ownerId) it.entrantId
        else it.ownerId
    }

    //Gets the other user's name when there ID loads in.
    LaunchedEffect(otherUserId) {
        if (!otherUserId.isNullOrBlank()) {
            UserRepository.getUser(
                deviceId = otherUserId,
                onResult = { user -> name = user?.name ?: "Unknown user" },
                onFail = { name = "Unknown user" }
            )
        }
    }

    //Always Scroll down to the most recent message
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            //Top bar with back arrow and name of user you are messaging
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { navController.popBackStack() }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        tint = MaterialTheme.colorScheme.onSurface,
                        contentDescription = "Back button"
                    )
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            //Scrollable list of all messages
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.messageId }) { message ->
                    //Fetches each message and calls MessageBubble to display them
                    MessageBubble(
                        message = message,
                        isMine = message.senderId == deviceId
                    )
                }
            }

            errorMessage?.let { Text(text = it, color = Color.Red) }

            selectedImageUri?.let { uri ->

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    AsyncImage(
                        model = uri,
                        contentDescription = "Selected attachment",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )

                    TextButton(
                        enabled = !isSending,
                        onClick = {
                            selectedImageUri = null
                        }
                    ) {
                        Text("Remove")
                    }
                }
            }

            //Send Message Bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                IconButton(
                    enabled = deviceId != null && !isSending,
                    onClick = {

                        imagePicker.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Attach image"
                    )
                }

                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    placeholder = { Text("Message...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f),
                    enabled = !isSending,
                )

                //Send Button
                Button(
                    enabled = deviceId != null &&
                            !isSending && (
                            messageText.isNotBlank() || selectedImageUri != null
                                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF2BA00),
                        contentColor = Color.White
                    ),
                    onClick = {
                        deviceId?.let { id ->
                            val sentText = messageText
                            isSending = true
                            errorMessage = null
                            ChatRepository.sendMessage(
                                chatId = chatId,
                                senderId = id,
                                message = sentText,
                                imageUri = selectedImageUri,
                                //If Message Sends, reset message bar
                                onSuccess = {
                                    isSending = false
                                    messageText = ""
                                    selectedImageUri = null
                                },
                                //If not display error
                                onFail = { exception ->
                                    isSending = false
                                    errorMessage = exception.message ?: "Can't send message"
                                }
                            )
                        }
                    }
                ) {
                    Text(
                        if (isSending) "Sending..." else "Send"
                    )
                }
            }
        }
    }
}

/**
 * Formats a message into a text bubble
 *
 * Stacks the messages with spacing and shows your messages on the right and
 * theirs on the left
 *
 * @param message message to be shown
 * @param isMine true if the current user sent the message
 */
@Composable
fun MessageBubble(
    message: Message,
    isMine: Boolean
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        //If it's your message put it on the right, else put it on the left
        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isMine) Color(0xFF248AFF) else Color(0xFFE5E5EA),
                contentColor = if (isMine) Color.White else Color.Black
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (message.imageUrl.isNotBlank()) {

                    AsyncImage(
                        model = message.imageUrl,
                        contentDescription = "Message attachment",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                }

                if (message.message.isNotBlank()) {

                    Text(
                        text = message.message,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                message.timestamp?.let { timestamp ->
                    val formatted =
                        SimpleDateFormat("h:mm a", LocalLocale.current.platformLocale)
                            .format(timestamp.toDate())
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}