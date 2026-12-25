package com.metrolist.music.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.music.utils.CosmeticActionResult
import com.metrolist.music.utils.CosmeticCategory
import com.metrolist.music.utils.CosmeticsSnapshot
import com.metrolist.music.utils.RewardsRepository
import com.metrolist.music.utils.RewardsSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RewardsViewModel @Inject constructor(
    private val rewardsRepository: RewardsRepository,
) : ViewModel() {
    val snapshot: StateFlow<RewardsSnapshot> = rewardsRepository.snapshot.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RewardsSnapshot(),
    )

    val cosmetics: StateFlow<CosmeticsSnapshot> = rewardsRepository.cosmetics.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CosmeticsSnapshot(),
    )

    private val _cosmeticEvents = MutableSharedFlow<CosmeticActionResult>(extraBufferCapacity = 8)
    val cosmeticEvents: SharedFlow<CosmeticActionResult> = _cosmeticEvents

    init {
        viewModelScope.launch { rewardsRepository.initializeAcknowledgments() }
    }

    fun acknowledgeTrophy(trophyId: String) {
        viewModelScope.launch { rewardsRepository.acknowledgeTrophy(trophyId) }
    }

    fun acknowledgeRoadmapIntro() {
        viewModelScope.launch { rewardsRepository.acknowledgeRoadmapIntro() }
    }

    fun buyOrClaimCosmetic(itemId: String) {
        viewModelScope.launch {
            _cosmeticEvents.emit(rewardsRepository.buyOrClaimCosmetic(itemId))
        }
    }

    fun equipCosmetic(itemId: String) {
        viewModelScope.launch { rewardsRepository.equipCosmetic(itemId) }
    }

    fun unequipCosmetic(category: CosmeticCategory) {
        viewModelScope.launch { rewardsRepository.unequipCosmetic(category) }
    }

    fun equipCustomBackground(revision: Long) {
        viewModelScope.launch { rewardsRepository.equipCustomBackground(revision) }
    }
}
