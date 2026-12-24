package com.metrolist.music.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.music.utils.RewardsRepository
import com.metrolist.music.utils.RewardsSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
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

    init {
        viewModelScope.launch { rewardsRepository.initializeAcknowledgments() }
    }

    fun acknowledgeTrophy(trophyId: String) {
        viewModelScope.launch { rewardsRepository.acknowledgeTrophy(trophyId) }
    }

    fun acknowledgeRoadmapIntro() {
        viewModelScope.launch { rewardsRepository.acknowledgeRoadmapIntro() }
    }
}
