package com.arnautmdev.llistapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arnautmdev.llistapp.data.model.Announcement
import com.arnautmdev.llistapp.data.repository.AnnouncementRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class AnnouncementUiState(
    val isLoading: Boolean = true,
    val announcements: List<Announcement> = emptyList(),
    val readIds: Set<String> = emptySet(),
    val errorMessage: String? = null
) {
    val unreadCount: Int
        get() = announcements.count { !readIds.contains(it.id) }
}

data class AnnouncementDetailState(
    val isLoading: Boolean = false,
    val announcement: Announcement? = null,
    val errorMessage: String? = null
)

class AnnouncementViewModel(
    private val repository: AnnouncementRepository = AnnouncementRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnnouncementUiState())
    val uiState: StateFlow<AnnouncementUiState> = _uiState.asStateFlow()

    private val _detailState = MutableStateFlow(AnnouncementDetailState())
    val detailState: StateFlow<AnnouncementDetailState> = _detailState.asStateFlow()

    private var currentUid: String? = null
    private var observeJob: Job? = null

    fun startObserving(uid: String) {
        if (uid.isBlank() || (currentUid == uid && observeJob?.isActive == true)) return
        currentUid = uid
        observe(uid)
    }

    fun retry() {
        val uid = currentUid ?: return
        observe(uid)
    }

    private fun observe(uid: String) {
        observeJob?.cancel()
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

        observeJob = viewModelScope.launch {
            combine(
                repository.getPublishedAnnouncements(),
                repository.getReadAnnouncementIds(uid)
            ) { announcementsResult, readIds ->
                Pair(announcementsResult, readIds)
            }.collect { (announcementsResult, readIds) ->
                announcementsResult
                    .onSuccess { list ->
                        _uiState.value = AnnouncementUiState(
                            isLoading = false,
                            announcements = list,
                            readIds = readIds,
                            errorMessage = null
                        )
                    }
                    .onFailure { e ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            readIds = readIds,
                            errorMessage = e.localizedMessage ?: "Error en carregar els comunicats"
                        )
                    }
            }
        }
    }

    fun loadAnnouncementDetail(announcementId: String, uid: String) {
        if (announcementId.isBlank()) {
            _detailState.value = AnnouncementDetailState(
                isLoading = false,
                announcement = null,
                errorMessage = "Identificador de comunicat no vàlid"
            )
            return
        }

        // First try from already loaded list for instant display
        val cached = _uiState.value.announcements.firstOrNull { it.id == announcementId }
        if (cached != null) {
            _detailState.value = AnnouncementDetailState(
                isLoading = false,
                announcement = cached,
                errorMessage = null
            )
            markAsRead(uid, announcementId)
            return
        }

        // Otherwise fetch directly from Firestore (e.g. when opened from a notification)
        _detailState.value = AnnouncementDetailState(isLoading = true)
        viewModelScope.launch {
            repository.getAnnouncementById(announcementId)
                .onSuccess { announcement ->
                    _detailState.value = AnnouncementDetailState(
                        isLoading = false,
                        announcement = announcement,
                        errorMessage = null
                    )
                    markAsRead(uid, announcementId)
                }
                .onFailure { e ->
                    _detailState.value = AnnouncementDetailState(
                        isLoading = false,
                        announcement = null,
                        errorMessage = e.localizedMessage ?: "No s'ha pogut carregar el comunicat"
                    )
                }
        }
    }

    fun markAsRead(uid: String, announcementId: String) {
        if (uid.isBlank() || announcementId.isBlank()) return
        if (_uiState.value.readIds.contains(announcementId)) return

        // Optimistically update local UI state
        _uiState.value = _uiState.value.copy(
            readIds = _uiState.value.readIds + announcementId
        )

        viewModelScope.launch {
            repository.markAsRead(uid, announcementId)
        }
    }

    fun clear() {
        observeJob?.cancel()
        currentUid = null
        _uiState.value = AnnouncementUiState(isLoading = false)
        _detailState.value = AnnouncementDetailState()
    }
}
