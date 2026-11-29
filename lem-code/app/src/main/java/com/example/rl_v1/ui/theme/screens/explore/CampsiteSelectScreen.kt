package com.example.rl_v1.ui.theme.screens.explore

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.rl_v1.ui.theme.components.Header1
import com.example.rl_v1.ui.theme.components.LargeButtonPrimary
import com.example.rl_v1.ui.theme.components.PrimaryTextBox
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.components.SmallButtonPrimary
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import com.example.rl_v1.ui.theme.components.CampsiteCard
import com.example.rl_v1.ui.theme.theme.Cream
import com.example.rl_v1.ui.theme.theme.Forest

/** List of campsites matching the search and filters. Tapping one runs [onCampsiteClick] with its id. */
@Composable
fun CampsiteSelectScreen(vm: CampsiteViewModel, onBack: () -> Unit, onCampsiteClick: (String) -> Unit){
    val campsites by vm.filteredCampsites.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    Box(Modifier
        .fillMaxSize()
        .background(Cream)) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp)
        ) {
            item{
                // Back arrow
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Forest
                        )
                    }
                }
            }
            item {
                ScreenHeader("Select a Campsite")
            }
            message?.let { text ->
                item { Text(text, color = Color.Red) }
            }
            item{
                Text(text = "${campsites.size} campsites", fontWeight = FontWeight.SemiBold )
                Spacer(Modifier.height(12.dp))

            }

            item{
                Header1(" Best Matches")
            }
            items(campsites, key = { it.id }) { campsite ->
                CampsiteCard(
                    campsite,
                    Modifier.fillMaxWidth(),
                    onClick = { onCampsiteClick(campsite.id) }
                )
            }
            item {
                LargeButtonPrimary(text = "Back to map", onClick = onBack)
            }
        }
    }
}

