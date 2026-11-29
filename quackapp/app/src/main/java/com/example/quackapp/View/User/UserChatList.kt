package com.example.quackapp.View.User

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.quackapp.Controller.ChatRepository
import com.example.quackapp.Controller.DeviceIdGetter
import com.example.quackapp.Controller.UserRepository
import com.example.quackapp.Model.Chat
import com.example.quackapp.R
import com.example.quackapp.View.Entrant.EntrantScaffold
import com.example.quackapp.View.Owner.OwnerScaffold
import com.example.quackapp.View.Owner.isOwnerMode
import com.example.quackapp.View.SearchBar


/**
 * Shows a list of all chats that either an entrant or owner has.
 *
 * Search bar at the top to search for chats
 * List of UserChatCards displaying quick info about the chat
 *
 * @param navController used for the navigation bar and to open a chat into a chat room screen
 */
@Composable
fun UserChatList (
    navController: NavController,
) {

    var deviceId by remember { mutableStateOf<String?>(null) }

    var chats by remember { mutableStateOf<List<Chat>>(emptyList()) }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    var query by remember { mutableStateOf("") }

    //Get the device id of the user
    LaunchedEffect(Unit) {
        DeviceIdGetter.getDeviceId(
            onSuccess = { id -> deviceId = id },
            onFail = { exception ->
                errorMessage = exception.message ?: "Can't get device ID"
            }
        )
    }

    val names = remember { mutableStateMapOf<String, String>() }

    LaunchedEffect(chats, deviceId) {
        val id = deviceId ?: return@LaunchedEffect

        chats.forEach { chat ->
            val otherUserId = if (id == chat.entrantId) chat.ownerId
                              else chat.entrantId

            if (otherUserId.isNotBlank() && otherUserId !in names) {
                UserRepository.getUser(
                    deviceId = otherUserId,
                    onResult = { user -> names[otherUserId] = user?.name ?: "" },
                    onFail = { errorMessage = "Can't load some names" }
                )
            }
        }
    }

    //Filter chats by the other user's name
    val filteredChats = chats.filter { chat ->
        val otherUserId = if (deviceId == chat.entrantId) chat.ownerId else chat.entrantId
        query.isBlank() || names[otherUserId].orEmpty().contains(query, ignoreCase = true)
    }

    //Get all chats
    DisposableEffect(deviceId) {
        val listener = deviceId?.let { id ->
            ChatRepository.listenForChats(
                deviceId = id,
                onResult = { result ->
                    //For each result (chat), add that to the list of chats (to be displayed)
                    chats = result
                    errorMessage = null
                },
                onFail = { exception ->
                    errorMessage = exception.message ?: "Can't load chats"
                }
            )
        }

        onDispose { listener?.remove() }
    }

    //Since UserChatList is used by both Entrant and Owner, we check for which scaffold to use
    val ownerMode = remember { isOwnerMode }
    val listContent: @Composable (PaddingValues) -> Unit = { innerPadding ->
        //Scrollable list of Search Bar + UserChatCard's
        LazyColumn(
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
            item {
                //Search Bar to search for chat rooms
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.duck),
                        contentDescription = "Logo",
                        modifier = Modifier.size(40.dp),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    SearchBar(
                        query = query,
                        whenQueryChanges = { query = it },
                        searchBarText = "Search...",
                        searchBarColor = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
            }

            //Shows us any errors we might have encountered
            errorMessage?.let { message ->
                item {
                    Text(text = message, color = Color.Red)
                }
            }

            //Filter chat rooms based on search
            deviceId?.let { id ->
                items(filteredChats, key = { it.chatId }) { chat ->
                    UserChatCard(
                        chat = chat,
                        deviceId = id,
                        onClick = {
                            navController.navigate("chat/${chat.chatId}")
                        },
                        onDelete = { ChatRepository.deleteChat(chat.chatId) }
                    )
                }
            }
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }

        }
    }

    //Checks if the user is an owner or entrant to display correct scaffold
    if (ownerMode) {
        OwnerScaffold(navController) { listContent(it) }
    } else {
        EntrantScaffold(modifier = Modifier, navController) { listContent(it) }
    }
}