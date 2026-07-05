package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseManager
import com.example.model.Reel
import com.example.model.User
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ReelsViewModel : ViewModel() {
    val reels: StateFlow<List<Reel>> = FirebaseManager.getReelsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _creatorProfiles = MutableStateFlow<Map<String, User>>(emptyMap())
    val creatorProfiles: StateFlow<Map<String, User>> = _creatorProfiles.asStateFlow()

    init {
        viewModelScope.launch {
            reels.collect { list ->
                val uids = list.map { it.user_id }.distinct()
                uids.forEach { uid ->
                    if (!_creatorProfiles.value.containsKey(uid)) {
                        launch {
                            val user = FirebaseManager.getProfile(uid)
                            if (user != null) {
                                _creatorProfiles.update { it + (uid to user) }
                            }
                        }
                    }
                }
            }
        }
    }
}
