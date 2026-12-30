package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChannelEntity
import com.example.data.local.PlayerPreferences
import com.example.data.local.PlaylistEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.parser.M3uPreset
import com.example.data.parser.ParsedChannel
import com.example.data.repository.IptvRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    HOME,
    CHANNELS,
    FAVORITES,
    PLAYLISTS
}

enum class ChannelSortOrder(val label: String) {
    DEFAULT("Default"),
    NAME_ASC("A to Z"),
    MOST_WATCHED("Most Watched"),
    FAVORITES_FIRST("Favorites First")
}

data class AddSourceUiState(
    val isOpen: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class GeneratorUiState(
    val isOpen: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

data class PlayerSessionState(
    val currentChannel: ChannelEntity? = null,
    val queue: List<ChannelEntity> = emptyList(),
    val isInPipMode: Boolean = false
)

class MainViewModel(
    private val repository: IptvRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _sortOrder = MutableStateFlow(ChannelSortOrder.DEFAULT)
    val sortOrder: StateFlow<ChannelSortOrder> = _sortOrder.asStateFlow()

    private val _addSourceState = MutableStateFlow(AddSourceUiState())
    val addSourceState: StateFlow<AddSourceUiState> = _addSourceState.asStateFlow()

    private val _generatorState = MutableStateFlow(GeneratorUiState())
    val generatorState: StateFlow<GeneratorUiState> = _generatorState.asStateFlow()

    private val _refreshingPlaylistId = MutableStateFlow<Long?>(null)
    val refreshingPlaylistId: StateFlow<Long?> = _refreshingPlaylistId.asStateFlow()

    private val _playerSession = MutableStateFlow(PlayerSessionState())
    val playerSession: StateFlow<PlayerSessionState> = _playerSession.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>()
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    val okHttpClient get() = repository.httpClient

    val playlists: StateFlow<List<PlaylistEntity>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChannels: StateFlow<List<ChannelEntity>> = repository.activeChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteChannels: StateFlow<List<ChannelEntity>> = repository.favoriteChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentChannels: StateFlow<List<ChannelEntity>> = repository.recentChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<PlayerPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerPreferences())

    val categories: StateFlow<List<String>> = allChannels
        .combine(_selectedCategory) { channels, _ ->
            val dynamic = channels.map { it.groupTitle.ifBlank { "General" } }
                .distinct()
                .sorted()
            listOf("All") + dynamic
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("All"))

    val filteredChannels: StateFlow<List<ChannelEntity>> = combine(
        allChannels,
        _searchQuery,
        _selectedCategory,
        _sortOrder
    ) { channels, query, category, sort ->
        val trimmed = query.trim()
        val matched = channels.filter { channel ->
            val catMatch = category == "All" || channel.groupTitle.equals(category, ignoreCase = true)
            val queryMatch = trimmed.isEmpty() ||
                channel.name.contains(trimmed, ignoreCase = true) ||
                channel.groupTitle.contains(trimmed, ignoreCase = true)
            catMatch && queryMatch
        }
        when (sort) {
            ChannelSortOrder.DEFAULT -> matched
            ChannelSortOrder.NAME_ASC -> matched.sortedBy { it.name.lowercase() }
            ChannelSortOrder.MOST_WATCHED -> matched.sortedByDescending { it.watchCount }
            ChannelSortOrder.FAVORITES_FIRST -> matched.sortedWith(
                compareByDescending<ChannelEntity> { it.isFavorite }.thenBy { it.name.lowercase() }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureStarterStreamsSeeded()
        }
        // Keep current player channel favorite flag synced reactively
        viewModelScope.launch {
            allChannels.collect { channels ->
                val current = _playerSession.value.currentChannel ?: return@collect
                val updated = channels.find { it.id == current.id }
                if (updated != null && updated != current) {
                    _playerSession.value = _playerSession.value.copy(currentChannel = updated)
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun openCategoryInChannels(category: String) {
        _selectedCategory.value = category
        _selectedTab.value = AppTab.CHANNELS
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setSortOrder(order: ChannelSortOrder) {
        _sortOrder.value = order
    }

    fun toggleGridView(useGrid: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUseGridView(useGrid)
        }
    }

    fun setShowWatermark(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowWatermark(show)
        }
    }

    fun setDefaultResizeMode(mode: Int) {
        viewModelScope.launch {
            preferencesRepository.setDefaultResizeMode(mode)
        }
    }

    fun playChannel(channel: ChannelEntity, contextQueue: List<ChannelEntity> = allChannels.value) {
        val queue = contextQueue.ifEmpty { listOf(channel) }
        _playerSession.value = _playerSession.value.copy(
            currentChannel = channel,
            queue = queue
        )
        viewModelScope.launch {
            repository.markWatched(channel.id)
        }
    }

    fun playNextChannel() {
        val session = _playerSession.value
        val current = session.currentChannel ?: return
        if (session.queue.isEmpty()) return
        val idx = session.queue.indexOfFirst { it.id == current.id }
        val next = session.queue[(idx + 1).mod(session.queue.size)]
        playChannel(next, session.queue)
    }

    fun playPreviousChannel() {
        val session = _playerSession.value
        val current = session.currentChannel ?: return
        if (session.queue.isEmpty()) return
        val idx = session.queue.indexOfFirst { it.id == current.id }
        val prev = session.queue[(idx - 1).mod(session.queue.size)]
        playChannel(prev, session.queue)
    }

    fun closePlayer() {
        _playerSession.value = _playerSession.value.copy(
            currentChannel = null,
            isInPipMode = false
        )
    }

    fun setInPipMode(inPip: Boolean) {
        _playerSession.value = _playerSession.value.copy(isInPipMode = inPip)
    }

    fun toggleFavorite(channel: ChannelEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(channel)
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearWatchHistory()
            _snackbarMessages.emit("Watch history cleared")
        }
    }

    fun openAddSourceDialog() {
        _addSourceState.value = AddSourceUiState(isOpen = true)
    }

    fun closeAddSourceDialog() {
        _addSourceState.value = AddSourceUiState(isOpen = false)
    }

    fun addRemotePlaylist(name: String, url: String) {
        viewModelScope.launch {
            _addSourceState.value = _addSourceState.value.copy(isLoading = true, errorMessage = null)
            repository.addRemotePlaylist(name, url)
                .onSuccess { count ->
                    _addSourceState.value = AddSourceUiState(isOpen = false)
                    _selectedCategory.value = "All"
                    _snackbarMessages.emit("Added $count channels")
                }
                .onFailure { error ->
                    _addSourceState.value = _addSourceState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Failed to load playlist"
                    )
                }
        }
    }

    fun loadPreset(preset: M3uPreset) {
        addRemotePlaylist(preset.title, preset.url)
    }

    fun importLocalPlaylist(name: String, uri: Uri) {
        viewModelScope.launch {
            _addSourceState.value = _addSourceState.value.copy(isLoading = true, errorMessage = null)
            repository.importLocalPlaylist(name, uri)
                .onSuccess { count ->
                    _addSourceState.value = AddSourceUiState(isOpen = false)
                    _selectedCategory.value = "All"
                    _snackbarMessages.emit("Imported $count channels from file")
                }
                .onFailure { error ->
                    _addSourceState.value = _addSourceState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Failed to read M3U file"
                    )
                }
        }
    }

    fun addSingleChannel(name: String, url: String, group: String, logoUrl: String?) {
        viewModelScope.launch {
            _addSourceState.value = _addSourceState.value.copy(isLoading = true, errorMessage = null)
            repository.addSingleChannel(name, url, group, logoUrl)
                .onSuccess {
                    _addSourceState.value = AddSourceUiState(isOpen = false)
                    _snackbarMessages.emit("Stream added to My Custom Streams")
                }
                .onFailure { error ->
                    _addSourceState.value = _addSourceState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Invalid stream URL"
                    )
                }
        }
    }

    fun refreshPlaylist(playlist: PlaylistEntity) {
        if (_refreshingPlaylistId.value != null) return
        viewModelScope.launch {
            _refreshingPlaylistId.value = playlist.id
            repository.refreshRemotePlaylist(playlist.id)
                .onSuccess { count ->
                    _snackbarMessages.emit("Refreshed ${playlist.name}: $count channels")
                }
                .onFailure { error ->
                    _snackbarMessages.emit("Refresh failed: ${error.message ?: "Network error"}")
                }
            _refreshingPlaylistId.value = null
        }
    }

    fun setPlaylistActive(playlist: PlaylistEntity, active: Boolean) {
        viewModelScope.launch {
            repository.setPlaylistActive(playlist.id, active)
        }
    }

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist.id)
            _snackbarMessages.emit("Deleted ${playlist.name}")
        }
    }

    fun openGeneratorDialog() {
        _generatorState.value = GeneratorUiState(isOpen = true)
    }

    fun closeGeneratorDialog() {
        _generatorState.value = GeneratorUiState(isOpen = false)
    }

    fun saveGeneratedPlaylist(name: String, channels: List<ParsedChannel>) {
        viewModelScope.launch {
            _generatorState.value = _generatorState.value.copy(isSaving = true, errorMessage = null)
            repository.saveGeneratedPlaylist(name, channels)
                .onSuccess { count ->
                    _generatorState.value = GeneratorUiState(isOpen = false)
                    _selectedCategory.value = "All"
                    _snackbarMessages.emit("Created playlist with $count channels")
                }
                .onFailure { error ->
                    _generatorState.value = _generatorState.value.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "Failed to save playlist"
                    )
                }
        }
    }

    fun prepareExportForPlaylist(
        playlist: PlaylistEntity,
        onReady: (fileName: String, content: String) -> Unit
    ) {
        viewModelScope.launch {
            repository.buildPlaylistM3u(playlist.id)
                .onSuccess { (fileName, content) ->
                    onReady(fileName, content)
                }
                .onFailure { error ->
                    _snackbarMessages.emit(error.message ?: "Unable to export playlist")
                }
        }
    }

    fun writeExportedM3u(uri: Uri, content: String) {
        viewModelScope.launch {
            repository.writeTextToUri(uri, content)
                .onSuccess {
                    _snackbarMessages.emit("Saved .m3u playlist file")
                }
                .onFailure { error ->
                    _snackbarMessages.emit("Export failed: ${error.message ?: "File error"}")
                }
        }
    }

    fun notifyMessage(message: String) {
        viewModelScope.launch {
            _snackbarMessages.emit(message)
        }
    }

    class Factory(
        private val repository: IptvRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, preferencesRepository) as T
        }
    }
}
