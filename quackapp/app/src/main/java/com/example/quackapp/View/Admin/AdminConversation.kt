package com.example.quackapp.View.Admin

import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.quackapp.Controller.AdminCommunicationLogsController
import com.example.quackapp.Controller.AdminConversationController
import com.example.quackapp.Model.Message
import java.text.DateFormat
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.ContentScale


/**
 * Allows admins to review all messages within a
 * selected conversation, read-only.
 *
 * Supports US 03.12.01.
 *
 * @param navController Used to navigate between screens
 * @param viewModel Controller responsible for retrieving messages
 */
@Composable
fun AdminConversation(
    navController: NavController,
    viewModel: AdminConversationController = viewModel()
) {

    AdminScaffold(
        navController = navController,
        title = "Conversation log"
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),

                horizontalArrangement = Arrangement.SpaceBetween,

                verticalAlignment = Alignment.CenterVertically
            ) {

                TextButton(
                    onClick = { navController.popBackStack() },

                    modifier = Modifier.testTag("backToLogs")
                ) {

                    Text(
                        text = "Back to logs",
                        color = AdminOrange
                    )
                }

                Text(
                    text = "Read-only",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            HorizontalDivider()

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {

                when {

                    viewModel.isLoading -> {

                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    viewModel.errorMessage != null -> {

                        Text(
                            text = viewModel.errorMessage ?: "Unable to load messages",

                            color = MaterialTheme.colorScheme.error,

                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp)
                        )
                    }

                    viewModel.messages.isEmpty() -> {

                        Text(
                            text = "No messages in this conversation.",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    else -> {

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

                            items(
                                items = viewModel.messages,
                                key = { it.messageId }
                            ) { message ->

                                MessageLogCard(
                                    message = message,
                                    userNames = viewModel.userNames
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Displays an individual message in the admin conversation log.
 *
 * @param message Message being displayed
 * @param userNames Map of device IDs to user display names
 */
@Composable
fun MessageLogCard(
    message: Message,
    userNames: Map<String, String>
) {

    val senderName = userNames[message.senderId] ?: message.senderId

    val recipientName = userNames[message.recipientId] ?: message.recipientId

    val formattedDate = remember(message.timestamp) {

        message.timestamp?.let {

            DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM,
                DateFormat.SHORT
            ).format(it.toDate())

        } ?: "Unknown Date"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("messageLogCard"),

        shape = RoundedCornerShape(12.dp),

        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                text = "From: $senderName",
                fontWeight = FontWeight.Bold
            )

            Text("To: $recipientName")

            Text(
                text = formattedDate,
                style = MaterialTheme.typography.bodySmall
            )

            HorizontalDivider()

            if (message.imageUrl.isNotBlank()) {

                AsyncImage(
                    model = message.imageUrl,
                    contentDescription = "Message attachment",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                )
            }

            if (message.message.isNotBlank()) {

                Text(
                    text = message.message,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

        }
    }

}
