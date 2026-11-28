package com.example.quackapp.View.Owner

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavController
import com.example.quackapp.Model.NavBarLists
import com.example.quackapp.View.NavBar


var isOwnerMode = false
/**
 * Provides Navigation Bar to all Owner Screens that use it
 *
 * Adds the navigation bar (NavBarLists.owner) to the bottom of screens that use OwnerScaffold.
 *
 * @param navController Used to allow navigation between screens
 * @param topBar Used in OwnerReservationHistoryScreen at the top of the screen
 * @param snackbarHost Used in OwnerReservationHistoryScreen to display multiple clickable tabs
 * @param content Applies Padding
 */

@Composable
fun OwnerScaffold(
    navController: NavController,
    topBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    LaunchedEffect(Unit) { isOwnerMode = true }
    Scaffold(
        topBar = topBar,
        snackbarHost = snackbarHost,
        bottomBar = { NavBar(navController, NavBarLists.owner) },
        content = content
    )

}