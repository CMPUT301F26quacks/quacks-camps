package com.example.quackapp.View.Admin

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.quackapp.Controller.AdminController
import com.example.quackapp.Model.Campsite
import com.example.quackapp.Model.Lottery
import com.example.quackapp.View.toDisplayDate

/**
 * Admin "Manage Lotteries" screen: every lottery that hasnt been drawn yet,
 * with a "Draw now" button so the admin can start the booking period without
 * waiting for registration to end (mostly so we can demo the lottery).
 *
 * @param navController used by the admin nav bar.
 * @param viewModel provides the open lotteries and the force draw.
 */
@Composable
fun AdminLotteries(
    navController: NavController,
    viewModel: AdminController = viewModel()
) {
    val lotteries by viewModel.openLotteries.collectAsState()
    val campsites by viewModel.campsites.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(viewModel.deleteError) {
        viewModel.deleteError?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    LaunchedEffect(viewModel.deleteSuccess) {
        viewModel.deleteSuccess?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    AdminScaffold(navController, title = "Lotteries") { innerPadding ->
        AdminLotteriesContent(
            modifier = Modifier.padding(innerPadding),
            lotteries = lotteries,
            campsites = campsites,
            onDrawLottery = { viewModel.forceDraw(it) }
        )
    }
}


/**
 * Stateless list body so it can be intent tested with fake lotteries.
 *
 * @param modifier padding from the scaffold.
 * @param lotteries the open lotteries.
 * @param campsites every campsite, used to show the campsite names for each lottery.
 * @param onDrawLottery called when the admin confirms drawing a lottery.
 */
@Composable
fun AdminLotteriesContent(
    modifier: Modifier = Modifier,
    lotteries: List<Lottery>,
    campsites: List<Campsite>,
    onDrawLottery: (Lottery) -> Unit
) {
    var lotteryToDraw by remember { mutableStateOf<Lottery?>(null) }

    if (lotteries.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No open lotteries")
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(lotteries, key = { it.lotteryID }) { lottery ->
                AdminLotteryCard(
                    title = lotteryTitle(lottery, campsites),
                    lottery = lottery,
                    onDrawClick = { lotteryToDraw = lottery }
                )
            }
        }
    }

    lotteryToDraw?.let { lottery ->
        AlertDialog(
            onDismissRequest = { lotteryToDraw = null },
            title = { Text("Draw lottery now?") },
            text = { Text("\"${lotteryTitle(lottery, campsites)}\" will close and the winners will be picked right away. This can't be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDrawLottery(lottery)
                        lotteryToDraw = null
                    },
                    modifier = Modifier.testTag("confirmDraw")
                ) { Text("Draw", color = Color.Red) }
            },
            dismissButton = {
                TextButton(onClick = { lotteryToDraw = null }) { Text("Cancel") }
            }
        )
    }
}


/**
 * Blue lottery card: campsite names, registration end, waitlist size and a "Draw now" button.
 *
 * @param title the campsite names for the lottery.
 * @param lottery the lottery to show.
 * @param onDrawClick called when "Draw now" is tapped.
 */
@Composable
fun AdminLotteryCard(
    title: String,
    lottery: Lottery,
    onDrawClick: () -> Unit
) {
    var registrationEnd = "no end date"
    if (lottery.registrationPeriodEnd != null) {
        registrationEnd = lottery.registrationPeriodEnd!!.toDisplayDate()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AdminBlue, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                "Registration ends $registrationEnd    ${lottery.waitlist.size} in waitlist",
                color = Color.White,
                fontSize = 12.sp
            )
        }
        Button(
            onClick = onDrawClick,
            colors = ButtonDefaults.buttonColors(containerColor = AdminOrange, contentColor = Color.White)
        ) {
            Text("Draw now")
        }
    }
}


/**
 * Gets the names of the campsites in a lottery, same title the draw uses for the notifications.
 *
 * @param lottery the lottery.
 * @param campsites every campsite.
 * @return the campsite names joined with " & ", or "Campsite lottery" if none were found
 */
fun lotteryTitle(lottery: Lottery, campsites: List<Campsite>): String {
    val names = mutableListOf<String>()
    for (camp in campsites) {
        if (camp.campId in lottery.campIds) {
            names.add(camp.name)
        }
    }
    if (names.isEmpty()) {
        return "Campsite lottery"
    }
    return names.joinToString(" & ")
}
