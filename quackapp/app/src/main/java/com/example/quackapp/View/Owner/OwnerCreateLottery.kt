package com.example.quackapp.View.Owner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults.iconButtonColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.text.isDigitsOnly
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.quackapp.Controller.OwnerCreateLotteryController
import com.example.quackapp.Model.SaveStatus
import com.example.quackapp.Model.Lottery
import com.example.quackapp.View.DateRangePickerField
import com.example.quackapp.View.todayUtcMillis

/**
 * Screen for listing [Campsite] into a [Lottery]
 * @param navController navController object used to navigate to this screen
 * @param viewModel the controller used with this screen. Default [OwnerCreateLotteryController]
*/
@Composable
fun OwnerCreateLottery(
    navController: NavController,
    viewModel: OwnerCreateLotteryController = viewModel()
    ) {

    var numWinners by remember { mutableStateOf("") }
    var waitlistCap by remember { mutableStateOf("") }
    val status by viewModel.status.collectAsState()

    LaunchedEffect(status) {
        if (status is SaveStatus.Success){
            viewModel.registrationStart = null
            viewModel.registrationEnd = null
            viewModel.bookingStart = null
            viewModel.bookingEnd = null
            numWinners = ""
            waitlistCap = ""
            navController.popBackStack()
        }
    }
    OwnerScaffold(
        navController = navController,
        topBar = {
            Surface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = 24.dp,
                            start = 8.dp
                        )
                ) {
                    Row() {
                        IconButton(
                            onClick = { navController.popBackStack() },
                            modifier = Modifier.testTag("backButton")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                tint = MaterialTheme.colorScheme.onSurface,
                                contentDescription = "Back button"
                            )
                        }
                        Text(
                            text = "${viewModel.name} Lottery",
                            fontSize = 32.sp
                        )
                    }
                    Text("* signifies required field", color = Color.Red, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = buildAnnotatedString {
                append("Registration Period ")
                withStyle(style = SpanStyle(color = Color.Red)) {
                    append("*")
                }
            }, fontSize = 24.sp)

            DateRangePickerField(
                label = "Registration Period",
                startMillis = viewModel.registrationStart,
                endMillis = viewModel.registrationEnd,
                onRangeSelected = { s, e ->
                    viewModel.registrationStart = s; viewModel.registrationEnd = e
                },
                minDateMillis = todayUtcMillis(),
                modifier = Modifier.testTag("registrationDates")
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(text = buildAnnotatedString {
                append("Booking Period ")
                withStyle(style = SpanStyle(color = Color.Red)) {
                    append("*")
                }
            }, fontSize = 24.sp)

            DateRangePickerField(
                label = "Booking dates",
                startMillis = viewModel.bookingStart,
                endMillis = viewModel.bookingEnd,
                onRangeSelected = { s, e ->
                    viewModel.bookingStart = s; viewModel.bookingEnd = e
                },
                minDateMillis = (viewModel.registrationEnd?.plus(86400000))
                    ?: todayUtcMillis(), // 86400000 is one day in milliseconds
                modifier = Modifier.testTag("bookingDates")
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = buildAnnotatedString {
                    append("Number of Winners ")
                    withStyle(style = SpanStyle(color = Color.Red)) {
                        append("*")
                    }
                },
                fontSize = 24.sp
            )
            OutlinedTextField(
                value = numWinners,
                onValueChange = { input ->
                    if (input.isDigitsOnly() && input.isNotEmpty()) {
                        numWinners = input
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("numWinnersField")
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("Waitlist Capacity", fontSize = 24.sp)
            OutlinedTextField(
                value = waitlistCap,
                onValueChange = { input ->
                    if (input.isDigitsOnly()) {
                        waitlistCap = input
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("waitlistCapField")
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = buildAnnotatedString {
                append("Available Dates ")
                withStyle(style = SpanStyle(color = Color.Red)) {
                    append("*")
                }
            }, fontSize = 24.sp)

            DateRangePickerField(
                label = "Available Dates",
                startMillis = viewModel.availabilityStart,
                endMillis = viewModel.availabilityEnd,
                onRangeSelected = { s, e ->
                    viewModel.availabilityStart = s; viewModel.availabilityEnd = e
                },
                minDateMillis = (viewModel.bookingEnd?.plus(86400000))
                    ?: todayUtcMillis(), // 86400000 is one day in milliseconds
                modifier = Modifier.testTag("availabilityDates")
            )
            (status as? SaveStatus.Error)?.let {
                Text(
                    it.message,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 18.sp
                )
            }
            Button(
                onClick = {
                    viewModel.addLottery(
                        numWinners = numWinners,
                        waitlistCap = waitlistCap
                    )
                },
                enabled = status !is SaveStatus.Saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submitButton"),
                colors = ButtonDefaults.buttonColors(Color(0xFFFF9800)),
            ) {
                if (status is SaveStatus.Saving) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Submit")
                }
            }

        }
    }
}