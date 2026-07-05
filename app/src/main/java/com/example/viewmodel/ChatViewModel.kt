package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseManager
import com.example.model.Chat
import com.example.model.Message
import com.example.model.User
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ChatViewModel : ViewModel() {
    val chats: StateFlow<List<Chat>> = FirebaseManager.getChatsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    private val _activeMessages = MutableStateFlow<List<Message>>(emptyList())
    val activeMessages: StateFlow<List<Message>> = _activeMessages.asStateFlow()

    private val _userProfiles = MutableStateFlow<Map<String, User>>(emptyMap())
    val userProfiles: StateFlow<Map<String, User>> = _userProfiles.asStateFlow()

    // Real-time online presence indicators
    private val _onlineStatus = MutableStateFlow<Map<String, Boolean>>(
        mapOf(
            "nova_creator" to true,
            "kai_design" to false,
            "elena_tech" to true
        )
    )
    val onlineStatus: StateFlow<Map<String, Boolean>> = _onlineStatus.asStateFlow()

    // Simulated real-time typing indicators
    private val _typingStatus = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val typingStatus: StateFlow<Map<String, Boolean>> = _typingStatus.asStateFlow()

    private var messagesJob: Job? = null

    init {
        // Automatically fetch participant profiles
        viewModelScope.launch {
            chats.collect { chatList ->
                val myUid = FirebaseManager.currentUserUid ?: return@collect
                chatList.flatMap { it.participants_ids }
                    .filter { it != myUid && !_userProfiles.value.containsKey(it) }
                    .distinct()
                    .forEach { otherUid ->
                        launch {
                            val profile = FirebaseManager.getProfile(otherUid)
                            if (profile != null) {
                                _userProfiles.update { it + (otherUid to profile) }
                            }
                        }
                    }
            }
        }
    }

    fun selectChat(chatId: String) {
        _selectedChatId.value = chatId
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            FirebaseManager.getMessagesFlow(chatId).collect { msgList ->
                _activeMessages.value = msgList
                // Simulate periodic online presence and typing updates
                simulateTypingIfNeeded(chatId, msgList)
            }
        }
    }

    private fun simulateTypingIfNeeded(chatId: String, currentMessages: List<Message>) {
        if (currentMessages.isEmpty()) return
        val lastMsg = currentMessages.last()
        val myUid = FirebaseManager.currentUserUid
        
        // If last message was sent by current user, simulate a creative response from the creator after 2 seconds!
        if (lastMsg.sender_id == myUid) {
            val otherId = chats.value.find { it.chat_id == chatId }
                ?.participants_ids?.firstOrNull { it != myUid } ?: return
            
            viewModelScope.launch {
                // Set typing on
                _typingStatus.update { it + (otherId to true) }
                _onlineStatus.update { it + (otherId to true) }
                kotlinx.coroutines.delay(2500)
                
                // Typing off
                _typingStatus.update { it + (otherId to false) }
                
                val simulatedText = when {
                    lastMsg.text.lowercase().contains("hello") || lastMsg.text.lowercase().contains("hi") -> 
                        "Hello! Welcome to Aura. The executive black aesthetic looks spectacular here, doesn't it?"
                    lastMsg.text.lowercase().contains("reels") || lastMsg.text.lowercase().contains("video") -> 
                        "Our Reels render with hardware-accelerated 60fps buffers! Try scrolling them."
                    lastMsg.text.lowercase().contains("ai") || lastMsg.text.lowercase().contains("gemini") -> 
                        "Our post creator uses gemini-3.1-pro-preview with HIGH thinking to craft perfect elite captions!"
                    else -> 
                        "Aura's real-time sockets synced this instantly. What is your design project looking like today?"
                }
                
                FirebaseManager.sendMessage(chatId, simulatedText)
            }
        }
    }

    fun sendMessage(text: String, type: String = "text", mediaUrl: String = "") {
        val chatId = _selectedChatId.value ?: return
        viewModelScope.launch {
            FirebaseManager.sendMessage(chatId, text, type, mediaUrl)
        }
    }

    fun createOrGetChat(withUserId: String, onChatReady: (String) -> Unit) {
        viewModelScope.launch {
            val chatId = FirebaseManager.createChat(withUserId)
            if (chatId.isNotEmpty()) {
                selectChat(chatId)
                onChatReady(chatId)
            }
        }
    }
}
