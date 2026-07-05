package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseManager
import com.example.data.GeminiCaptionGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CreatePostViewModel : ViewModel() {
    private val _caption = MutableStateFlow("")
    val caption: StateFlow<String> = _caption.asStateFlow()

    private val _selectedMediaUrl = MutableStateFlow("https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=800&fit=crop")
    val selectedMediaUrl: StateFlow<String> = _selectedMediaUrl.asStateFlow()

    private val _isGeneratingCaption = MutableStateFlow(false)
    val isGeneratingCaption: StateFlow<Boolean> = _isGeneratingCaption.asStateFlow()

    fun updateCaption(newText: String) {
        _caption.value = newText
    }

    fun selectMedia(url: String) {
        _selectedMediaUrl.value = url
    }

    fun generateAiCaption(idea: String) {
        if (idea.isBlank()) return
        viewModelScope.launch {
            _isGeneratingCaption.value = true
            val aiCaption = GeminiCaptionGenerator.generateCaption(idea)
            _caption.value = aiCaption
            _isGeneratingCaption.value = false
        }
    }

    fun submitPost(onComplete: (Boolean) -> Unit) {
        val currentMedia = _selectedMediaUrl.value
        val currentCaption = _caption.value
        viewModelScope.launch {
            val success = FirebaseManager.addPost(currentCaption, listOf(currentMedia))
            if (success) {
                // Reset fields
                _caption.value = ""
                _selectedMediaUrl.value = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=800&fit=crop"
            }
            onComplete(success)
        }
    }
}
