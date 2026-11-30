package com.example.quackapp.View.Owner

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.quackapp.Controller.AdminReviewController
import com.example.quackapp.Model.Review

/**
 * Owner screen listing every rating and review on one campsite
 */
@Composable
fun OwnerCampsiteReviews(
    navController: NavController,
    viewModel: AdminReviewController = viewModel()
) {
    val reviews by viewModel.reviews.collectAsState()

    OwnerScaffold(
        navController = navController,
        topBar = {
            Surface(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp, start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            tint = MaterialTheme.colorScheme.onSurface,
                            contentDescription = "Back button"
                        )
                    }
                    Text(text = "Campsite Reviews", fontSize = 32.sp)
                }
            }
        }
    ) { innerPadding ->
        OwnerCampsiteReviewsContent(
            modifier = Modifier.padding(innerPadding),
            campsiteName = viewModel.campsiteName,
            reviews = reviews
        )
    }
}

/**
 * Stateless body of the owner reviews screen
 */
@Composable
fun OwnerCampsiteReviewsContent(
    modifier: Modifier = Modifier,
    campsiteName: String,
    reviews: List<Review>
) {
    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text(
            campsiteName,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        if (reviews.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No ratings or reviews yet")
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(reviews, key = { it.reviewID }) { review ->
                    OwnerReviewCard(review = review)
                }
            }
        }
    }
}

@Composable
private fun OwnerReviewCard(review: Review) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF248AFF), RoundedCornerShape(12.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("Entrant: ${review.entrantID.take(8)}", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
        if (review.rating > 0F) {
            Text("★ %.1f".format(review.rating), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        if (review.feedback.isNotBlank()) {
            Text(review.feedback, color = Color.White, fontSize = 16.sp)
        }
    }
}
