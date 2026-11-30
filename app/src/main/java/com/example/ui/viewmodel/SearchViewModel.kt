package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.WaveAppContainer
import com.example.model.SearchFilter
import com.example.model.SearchResults
import com.example.model.Track
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val selectedFilter: SearchFilter = SearchFilter.ALL,
    val isSearching: Boolean = false,
    val results: SearchResults = SearchResults(),
    val suggestions: List<String> = emptyList(),
    val emptyStatePopular: List<Track> = emptyList(),
    val emptyStateNewReleases: List<Track> = emptyList(),
    val isLoadingEmptyState: Boolean = true
)

@OptIn(FlowPreview::class)
class SearchViewModel(private val container: WaveAppContainer) : ViewModel() {

    private val repository = container.musicRepository

    val recentSearches: StateFlow<List<String>> = repository.recentSearchesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val queryFlow = MutableStateFlow("")

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val quickSuggestionCatalog = listOf(
        "Electronic", "Ambient", "Techno", "Synthwave", "Lo-Fi",
        "Indie Rock", "Jazz", "Acoustic", "Daft Punk", "Fred again",
        "Night Drive", "Chillhop", "Deep House", "Classical"
    )

    init {
        loadEmptyState()
        observeDebouncedSearch()
    }

    private fun loadEmptyState() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEmptyState = true) }
            val popular = repository.getPopularTracks()
            val releases = repository.getNewReleases()
            _uiState.update {
                it.copy(
                    isLoadingEmptyState = false,
                    emptyStatePopular = popular,
                    emptyStateNewReleases = releases
                )
            }
        }
    }

    private fun observeDebouncedSearch() {
        viewModelScope.launch {
            queryFlow
                .debounce(350L)
                .distinctUntilChanged()
                .collectLatest { q ->
                    if (q.isBlank()) {
                        _uiState.update {
                            it.copy(
                                isSearching = false,
                                results = SearchResults(),
                                suggestions = emptyList()
                            )
                        }
                    } else {
                        performSearch(q)
                    }
                }
        }
    }

    fun onQueryChange(newQuery: String) {
        val suggestions = if (newQuery.isBlank()) emptyList() else {
            val fromCatalog = quickSuggestionCatalog.filter {
                it.contains(newQuery, ignoreCase = true) && !it.equals(newQuery, ignoreCase = true)
            }
            val fromRecent = recentSearches.value.filter {
                it.contains(newQuery, ignoreCase = true) && !it.equals(newQuery, ignoreCase = true)
            }
            (fromRecent + fromCatalog).distinct().take(5)
        }

        _uiState.update {
            it.copy(
                query = newQuery,
                suggestions = suggestions,
                isSearching = newQuery.isNotBlank()
            )
        }
        queryFlow.value = newQuery
    }

    fun submitSearch(query: String = _uiState.value.query) {
        val clean = query.trim()
        if (clean.isBlank()) return
        onQueryChange(clean)
        viewModelScope.launch {
            repository.saveRecentSearch(clean)
            performSearch(clean)
        }
    }

    fun selectFilter(filter: SearchFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun deleteRecentSearch(query: String) {
        viewModelScope.launch {
            repository.deleteRecentSearch(query)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            repository.clearRecentSearches()
        }
    }

    private suspend fun performSearch(query: String) {
        _uiState.update { it.copy(isSearching = true) }
        val results = repository.searchAll(query)
        _uiState.update {
            it.copy(
                isSearching = false,
                results = results
            )
        }
    }

    companion object {
        fun factory(container: WaveAppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SearchViewModel(container) as T
                }
            }
    }
}
