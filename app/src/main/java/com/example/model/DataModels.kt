package com.example.model

data class User(
    val uid: String = "",
    val username: String = "",
    val display_name: String = "",
    val bio: String = "",
    val profile_pic_url: String = "",
    val followers_count: Int = 0,
    val following_count: Int = 0,
    val created_at: Long = System.currentTimeMillis(),
    val is_verified: Boolean = false
)

data class Post(
    val post_id: String = "",
    val user_id: String = "",
    val media_urls: List<String> = emptyList(),
    val caption: String = "",
    var likes_count: Int = 0,
    var comments_count: Int = 0,
    val created_at: Long = System.currentTimeMillis()
)

data class Comment(
    val comment_id: String = "",
    val user_id: String = "",
    val comment_text: String = "",
    val created_at: Long = System.currentTimeMillis()
)

data class Reel(
    val reel_id: String = "",
    val user_id: String = "",
    val video_url: String = "",
    val thumbnail_url: String = "",
    val caption: String = "",
    val audio_title: String = "",
    val likes_count: Int = 0,
    val views_count: Int = 0,
    val created_at: Long = System.currentTimeMillis()
)

data class Story(
    val story_id: String = "",
    val user_id: String = "",
    val media_url: String = "",
    val media_type: String = "image", // "image" or "video"
    val expires_at: Long = System.currentTimeMillis() + (24 * 60 * 60 * 1000), // 24 Hours
    val created_at: Long = System.currentTimeMillis()
)

data class Chat(
    val chat_id: String = "",
    val participants_ids: List<String> = emptyList(),
    val last_message: String = "",
    val last_message_time: Long = System.currentTimeMillis()
)

data class Message(
    val message_id: String = "",
    val sender_id: String = "",
    val text: String = "",
    val media_url: String = "",
    val type: String = "text", // "text", "image", "audio"
    val timestamp: Long = System.currentTimeMillis(),
    val is_read: Boolean = false
)
