package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseManager
import com.example.model.Comment
import com.example.model.Post
import com.example.model.Story
import com.example.model.User
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class FeedViewModel : ViewModel() {
    val posts: StateFlow<List<Post>> = FirebaseManager.getPostsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stories: StateFlow<List<Story>> = FirebaseManager.getStoriesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _creatorProfiles = MutableStateFlow<Map<String, User>>(emptyMap())
    val creatorProfiles: StateFlow<Map<String, User>> = _creatorProfiles.asStateFlow()

    init {
        // Observe posts to load creator profiles automatically
        viewModelScope.launch {
            posts.collect { list ->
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
        
        // Observe stories to load story creator profiles
        viewModelScope.launch {
            stories.collect { list ->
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

    fun toggleLike(postId: String) {
        viewModelScope.launch {
            FirebaseManager.toggleLike(postId)
        }
    }

    fun getComments(postId: String): Flow<List<Comment>> {
        return FirebaseManager.getCommentsFlow(postId)
    }

    fun addComment(postId: String, text: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = FirebaseManager.addComment(postId, text)
            onComplete(success)
        }
    }

    fun addStory(mediaUrl: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = FirebaseManager.addStory(mediaUrl, "image")
            onComplete(success)
        }
    }
}
