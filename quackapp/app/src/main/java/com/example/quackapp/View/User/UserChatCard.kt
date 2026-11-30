package com.example.quackapp.View.User

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.unit.dp
import com.example.quackapp.Controller.UserRepository
import com.example.quackapp.Model.Chat
import java.text.SimpleDateFormat

/**
 * Shows info about a chat room to either Entrant or Owner
 *
 * Shows the other user in the chat room's name
 * Last message sent in that chat, along with its timestamp and sender
 *
 * @param chat inputted chat to show info about
 * @param deviceId device ID of the current user, used to find the other user's ID in that chat room
 * @param onClick called when the card is clicked
 * @param modifier modifier applied to that card
 */
@Composable
fun UserChatCard(
    chat: Chat,
    deviceId: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {

    val otherUserId = if (deviceId == chat.ownerId) chat.entrantId else chat.ownerId

    var name by remember(otherUserId) { mutableStateOf("") }

    //Get other User's ID
    LaunchedEffect(otherUserId) {
        UserRepository.getUser(
            deviceId = otherUserId,
            onResult = { user ->
                name = user?.name ?: ""
            },
            onFail = { name = "" }
        )
    }


    var lastMessageSenderName by remember(chat.lastMessageSender) { mutableStateOf("") }
    //Uses the ID of the sender who sent the last message to get their name (shown in card)
    LaunchedEffect(chat.lastMessageSender) {
        if (chat.lastMessageSender.isNotBlank()) {
            UserRepository.getUser(
                deviceId = chat.lastMessageSender,
                onResult = { user -> lastMessageSenderName = user?.name ?: "Unknown user" },
                onFail = { lastMessageSenderName = "Unknown user" }
            )
        }
    }

    var showMenu by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF248AFF),
            contentColor = Color.White,
        ),
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth(),

        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        //Chat Card Summary Details
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                //Name of Chat
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineLarge
                )

                //Three dots menu
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Chat 3 dot menu")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Delete chat") },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (chat.lastMessage.isNotBlank()) {
                    //Last Message sent in chat
                    Text(
                        text = "${lastMessageSenderName}: ${chat.lastMessage}",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                //Last Message timestamp sent in chat
                chat.lastMessageTimestamp?.let { timestamp ->
                    val formatted =
                        SimpleDateFormat("h:mm a", LocalLocale.current.platformLocale)
                            .format(timestamp.toDate())
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

        }
    }

}