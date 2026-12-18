package com.animeExplorer.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.animeExplorer.data.local.AnimeEntity
import com.animeExplorer.data.repository.AnimeRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import android.content.Context
import com.animeExplorer.util.NetworkChecker

/**
 * State class representing the UI state for the anime list screen.
 * @author Udit
 */

enum class AnimeListErrorType {
    NO_INTERNET,
    OTHER
}

data class AnimeListState(
    val animeList: List<AnimeEntity> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val errorType: AnimeListErrorType? = null,
    val isRefreshing: Boolean = false
)


/**
 * ViewModel for managing anime list screen state and business logic.
 * Handles loading, refreshing, and error states for the anime list.
 * Survives configuration changes and maintains state during screen rotations.
 * @param repository Repository for anime data operations.
 * @param mainDispatcher Dispatcher for UI operations.
 * @author Udit
 */
class AnimeListViewModel(
    private val repository: AnimeRepository,
    private val mainDispatcher: CoroutineDispatcher,
    private val appContext: Context
) : ViewModel() {
    
    private val _state = MutableStateFlow(AnimeListState())
    val state: StateFlow<AnimeListState> = _state.asStateFlow()
    
    init {
        loadAnimeList()
    }
    
    /**
     * Loads the anime list from the repository.
     * Handles both initial loading and refresh scenarios.
     * @param forceRefresh If true, ignores cached data and fetches from API.
     * @author Udit
     */
    fun loadAnimeList(forceRefresh: Boolean = false) {
        viewModelScope.launch(mainDispatcher) {
            _state.value = _state.value.copy(
                isLoading = !forceRefresh,
                isRefreshing = forceRefresh,
                error = null,
                errorType = null
            )
            
            repository.getTopAnime(forceRefresh)
                .onSuccess { animeList ->
                    _state.value = _state.value.copy(
                        animeList = animeList,
                        isLoading = false,
                        isRefreshing = false,
                        error = null,
                        errorType = null
                    )
                }

                .onFailure { exception ->
                    val errorType =
                        if (!NetworkChecker.isInternetAvailable(appContext) &&
                            _state.value.animeList.isEmpty()
                        ) {
                            AnimeListErrorType.NO_INTERNET
                        } else {
                            AnimeListErrorType.OTHER
                        }

                    _state.value = _state.value.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = exception.message ?: "Unknown error occurred",
                        errorType = errorType
                    )
                }
        }
    }
    
    /**
     * Refreshes the anime list by forcing a fresh API call.
     * This method is called when user manually refreshes the list.
     * @author Udit
     */
    fun refresh() {
        loadAnimeList(forceRefresh = true)
    }
}
