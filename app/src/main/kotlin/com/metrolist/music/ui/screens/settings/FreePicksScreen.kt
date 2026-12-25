package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.UserAvatarKey
import com.metrolist.music.ui.component.HuniAvatar
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.CosmeticCategory
import com.metrolist.music.utils.CosmeticCatalog
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.RewardsViewModel
import kotlinx.coroutines.launch

@Composable
fun FreePicksScreen(
    navController: NavController,
    viewModel: RewardsViewModel = hiltViewModel(),
) {
    val cosmetics by viewModel.cosmetics.collectAsStateWithLifecycle()
    val avatarId by rememberPreference(UserAvatarKey, "avatar_amber")
    val freeCategories = CosmeticCatalog.unusedFreePickCategories(cosmetics.freePicksUsed)
    var selectedHat by remember { mutableStateOf<String?>(null) }
    var selectedFrame by remember { mutableStateOf<String?>(null) }
    var selectedBackground by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Free picks") },
                navigationIcon = {
                    IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
                        androidx.compose.material3.Icon(
                            painter = androidx.compose.ui.res.painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                HuniAvatar(
                    avatarId = avatarId,
                    hatId = selectedHat ?: cosmetics.equippedHat,
                    glassesId = cosmetics.equippedGlasses,
                    frameId = selectedFrame ?: cosmetics.equippedFrame,
                    modifier = Modifier.size(128.dp),
                )
            }
            if (freeCategories.contains(CosmeticCategory.HAT)) {
                Text("Choose a free hat", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(CosmeticCatalog.hats) { item ->
                        FreePickPreview(
                            selected = selectedHat == item.id,
                            onClick = { selectedHat = item.id },
                        ) {
                            HuniAvatar(avatarId, Modifier.size(72.dp), hatId = item.id)
                        }
                    }
                }
            }
            if (freeCategories.contains(CosmeticCategory.FRAME)) {
                Text("Choose a free frame", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(CosmeticCatalog.frames) { item ->
                        FreePickPreview(
                            selected = selectedFrame == item.id,
                            onClick = { selectedFrame = item.id },
                        ) {
                            HuniAvatar(avatarId, Modifier.size(72.dp), frameId = item.id)
                        }
                    }
                }
            }
            if (freeCategories.contains(CosmeticCategory.BACKGROUND)) {
                Text("Choose a free background", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(CosmeticCatalog.backgrounds.take(6)) { item ->
                        FreePickPreview(
                            selected = selectedBackground == item.id,
                            onClick = { selectedBackground = item.id },
                        ) {
                            Box(Modifier.size(72.dp)) {
                                com.metrolist.music.ui.component.HuniBackground(item.id, Modifier.matchParentSize())
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { navController.popBackStack() }) { Text("Later") }
                Button(
                    onClick = {
                        scope.launch {
                            selectedHat?.let { viewModel.buyOrClaimCosmetic(it) }
                            selectedFrame?.let { viewModel.buyOrClaimCosmetic(it) }
                            selectedBackground?.let { viewModel.buyOrClaimCosmetic(it) }
                            navController.popBackStack()
                        }
                    },
                    enabled = selectedHat != null || selectedFrame != null || selectedBackground != null,
                ) { Text("Claim") }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FreePickPreview(selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Box(Modifier.padding(6.dp)) { content() }
    }
}
