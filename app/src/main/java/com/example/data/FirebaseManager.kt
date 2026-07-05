package com.example.data

import android.util.Log
import com.example.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

object FirebaseManager {
    private const val TAG = "FirebaseManager"
    
    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    val db: FirebaseFirestore by lazy {
        val store = FirebaseFirestore.getInstance()
        // Configure offline-first persistence
        val settings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .build()
        store.firestoreSettings = settings
        store
    }

    init {
        // Run seed data check in the background
        db.collection("posts").limit(1).get()
            .addOnSuccessListener { querySnapshot ->
                if (querySnapshot.isEmpty) {
                    Log.d(TAG, "Database is empty. Seeding initial premium content...")
                    seedInitialData()
                } else {
                    Log.d(TAG, "Database already has content. Seeding skipped.")
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to check if database is empty for seeding", e)
            }
    }

    // --- AUTHENTICATION ---
    
    val currentUserUid: String?
        get() = auth.currentUser?.uid

    suspend fun getProfile(uid: String): User? {
        return try {
            val snapshot = db.collection("users").document(uid).get().await()
            snapshot.toObject(User::class.java)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting profile for $uid", e)
            null
        }
    }

    suspend fun createOrUpdateUser(user: User) {
        try {
            db.collection("users").document(user.uid).set(user).await()
        } catch (e: Exception) {
            Log.e(TAG, "Error saving user", e)
        }
    }

    // --- REAL-TIME FEEDS ---

    fun getPostsFlow(): Flow<List<Post>> = callbackFlow {
        val listener = db.collection("posts")
            .orderBy("created_at", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.e(TAG, "Listen failed for posts", e)
                    close(e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val posts = snapshot.toObjects(Post::class.java)
                    trySend(posts)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun addPost(caption: String, mediaUrls: List<String>): Boolean {
        val uid = currentUserUid ?: return false
        val postId = db.collection("posts").document().id
        val newPost = Post(
            post_id = postId,
            user_id = uid,
            media_urls = mediaUrls,
            caption = caption,
            created_at = System.currentTimeMillis()
        )
        return try {
            db.collection("posts").document(postId).set(newPost).await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create post", e)
            false
        }
    }

    suspend fun toggleLike(postId: String): Int {
        val uid = currentUserUid ?: return 0
        val postRef = db.collection("posts").document(postId)
        val likeRef = postRef.collection("likes").document(uid)

        return try {
            val hasLiked = likeRef.get().await().exists()
            db.runTransaction { transaction ->
                val snapshot = transaction.get(postRef)
                var likesCount = snapshot.getLong("likes_count")?.toInt() ?: 0

                if (hasLiked) {
                    transaction.delete(likeRef)
                    likesCount = (likesCount - 1).coerceAtLeast(0)
                } else {
                    transaction.set(likeRef, mapOf("user_id" to uid, "timestamp" to System.currentTimeMillis()))
                    likesCount += 1
                }
                transaction.update(postRef, "likes_count", likesCount)
                likesCount
            }.await()
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling like", e)
            0
        }
    }

    fun getCommentsFlow(postId: String): Flow<List<Comment>> = callbackFlow {
        val listener = db.collection("posts").document(postId)
            .collection("comments")
            .orderBy("created_at", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    close(e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    trySend(snapshot.toObjects(Comment::class.java))
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun addComment(postId: String, text: String): Boolean {
        val uid = currentUserUid ?: return false
        val postRef = db.collection("posts").document(postId)
        val commentId = postRef.collection("comments").document().id
        val newComment = Comment(
            comment_id = commentId,
            user_id = uid,
            comment_text = text,
            created_at = System.currentTimeMillis()
        )
        return try {
            db.runTransaction { transaction ->
                val snapshot = transaction.get(postRef)
                val commentsCount = (snapshot.getLong("comments_count")?.toInt() ?: 0) + 1
                
                transaction.set(postRef.collection("comments").document(commentId), newComment)
                transaction.update(postRef, "comments_count", commentsCount)
            }.await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add comment", e)
            false
        }
    }

    // --- IMMERSIVE REELS ---

    fun getReelsFlow(): Flow<List<Reel>> = callbackFlow {
        val listener = db.collection("reels")
            .orderBy("created_at", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    close(e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    trySend(snapshot.toObjects(Reel::class.java))
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun addReel(videoUrl: String, thumbnailUrl: String, caption: String, audioTitle: String): Boolean {
        val uid = currentUserUid ?: return false
        val reelId = db.collection("reels").document().id
        val reel = Reel(
            reel_id = reelId,
            user_id = uid,
            video_url = videoUrl,
            thumbnail_url = thumbnailUrl,
            caption = caption,
            audio_title = audioTitle,
            likes_count = 0,
            views_count = 0,
            created_at = System.currentTimeMillis()
        )
        return try {
            db.collection("reels").document(reelId).set(reel).await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post reel", e)
            false
        }
    }

    // --- DISAPPEARING STORIES ---

    fun getStoriesFlow(): Flow<List<Story>> = callbackFlow {
        // Query active stories (not expired)
        val listener = db.collection("stories")
            .whereGreaterThan("expires_at", System.currentTimeMillis())
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    close(e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val stories = snapshot.toObjects(Story::class.java)
                        .sortedByDescending { it.created_at }
                    trySend(stories)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun addStory(mediaUrl: String, mediaType: String): Boolean {
        val uid = currentUserUid ?: return false
        val storyId = db.collection("stories").document().id
        val story = Story(
            story_id = storyId,
            user_id = uid,
            media_url = mediaUrl,
            media_type = mediaType,
            expires_at = System.currentTimeMillis() + (24 * 60 * 60 * 1000),
            created_at = System.currentTimeMillis()
        )
        return try {
            db.collection("stories").document(storyId).set(story).await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post story", e)
            false
        }
    }

    // --- DIRECT MESSAGES (CHATS) ---

    fun getChatsFlow(): Flow<List<Chat>> = callbackFlow {
        val uid = currentUserUid ?: return@callbackFlow
        val listener = db.collection("chats")
            .whereArrayContains("participants_ids", uid)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    close(e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val chats = snapshot.toObjects(Chat::class.java)
                        .sortedByDescending { it.last_message_time }
                    trySend(chats)
                }
            }
        awaitClose { listener.remove() }
    }

    fun getMessagesFlow(chatId: String): Flow<List<Message>> = callbackFlow {
        val listener = db.collection("chats").document(chatId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    close(e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    trySend(snapshot.toObjects(Message::class.java))
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun sendMessage(chatId: String, text: String, type: String = "text", mediaUrl: String = ""): Boolean {
        val uid = currentUserUid ?: return false
        val messageId = db.collection("chats").document(chatId).collection("messages").document().id
        val msg = Message(
            message_id = messageId,
            sender_id = uid,
            text = text,
            media_url = mediaUrl,
            type = type,
            timestamp = System.currentTimeMillis(),
            is_read = false
        )
        return try {
            db.runBatch { batch ->
                val chatRef = db.collection("chats").document(chatId)
                batch.set(chatRef.collection("messages").document(messageId), msg)
                batch.update(chatRef, 
                    "last_message", if (type == "image") "Sent an image" else text,
                    "last_message_time", System.currentTimeMillis()
                )
            }.await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send message", e)
            false
        }
    }

    suspend fun createChat(withUserId: String): String {
        val uid = currentUserUid ?: return ""
        
        // Check if chat already exists
        val query = db.collection("chats")
            .whereArrayContains("participants_ids", uid)
            .get().await()
            
        for (doc in query.documents) {
            val participants = doc.get("participants_ids") as? List<*>
            if (participants != null && participants.contains(withUserId)) {
                return doc.id
            }
        }

        val chatId = db.collection("chats").document().id
        val chat = Chat(
            chat_id = chatId,
            participants_ids = listOf(uid, withUserId),
            last_message = "Premium Encrypted Chat Initialized",
            last_message_time = System.currentTimeMillis()
        )
        db.collection("chats").document(chatId).set(chat).await()
        return chatId
    }

    // --- SEED INITIAL PREMIUM DATA ---
    
    private fun seedInitialData() {
        val users = listOf(
            User("nova_creator", "nova_creator", "Nova • AI Creator", "Crafting tomorrow's visual languages with next-gen models.", "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150&h=150&fit=crop", 10200, 420, System.currentTimeMillis(), true),
            User("kai_design", "kai_design", "Kai S.", "Executive Design Director @ Aura. Redefining obsidian minimalism.", "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150&h=150&fit=crop", 8400, 210, System.currentTimeMillis(), true),
            User("elena_tech", "elena_tech", "Elena Rostova", "Tech Founder. Liquid silver & cyber aesthetics. Berlin.", "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150&h=150&fit=crop", 14300, 890, System.currentTimeMillis(), true)
        )

        val posts = listOf(
            Post(
                "post1", "nova_creator", 
                listOf("https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=800&fit=crop"), 
                "Simulated liquid obsidian waves breaking on royal electric indigo shores. Made with premium generative tools.", 
                582, 12, System.currentTimeMillis() - 3600000
            ),
            Post(
                "post2", "kai_design", 
                listOf("https://images.unsplash.com/photo-1600585154340-be6161a56a0c?w=800&fit=crop"), 
                "Architectural minimalism. Brushed concrete meets obsidian glass panels. Ambient morning illumination.", 
                324, 8, System.currentTimeMillis() - 7200000
            ),
            Post(
                "post3", "elena_tech", 
                listOf("https://images.unsplash.com/photo-1547721064-da6cfb341d50?w=800&fit=crop"), 
                "Metallic dynamic fluid mechanics. Liquid Neon Silver draping across structures. Futuristic luxury concept.", 
                912, 34, System.currentTimeMillis() - 14400000
            )
        )

        val stories = listOf(
            Story("story1", "nova_creator", "https://images.unsplash.com/photo-1526047932273-341f2a7631f9?w=400&fit=crop", "image", System.currentTimeMillis() + 86400000, System.currentTimeMillis() - 1200000),
            Story("story2", "kai_design", "https://images.unsplash.com/photo-1549490349-8643362247b5?w=400&fit=crop", "image", System.currentTimeMillis() + 86400000, System.currentTimeMillis() - 2400000),
            Story("story3", "elena_tech", "https://images.unsplash.com/photo-1502602898657-3e91760cbb34?w=400&fit=crop", "image", System.currentTimeMillis() + 86400000, System.currentTimeMillis() - 3600000)
        )

        val reels = listOf(
            Reel(
                "reel1", "nova_creator", 
                "https://assets.mixkit.co/videos/preview/mixkit-neon-light-from-a-tunnel-in-the-night-42283-large.mp4", 
                "https://images.unsplash.com/photo-1511512578047-dfb367046420?w=600&fit=crop", 
                "Deep neon silver hyper-warp. Speeding through digital channels. #Aesthetic #HyperSpeed", 
                "Resonance - Lorn", 1234, 18900, System.currentTimeMillis() - 5000000
            ),
            Reel(
                "reel2", "elena_tech", 
                "https://assets.mixkit.co/videos/preview/mixkit-cyberpunk-city-at-night-with-bright-neon-lights-42280-large.mp4", 
                "https://images.unsplash.com/photo-1508739773434-c26b3d09e071?w=600&fit=crop", 
                "Tokyo late night rainfall. Reflective obsidian surfaces dripping with liquid cyan lights.", 
                "Cyberpunk Night - Kavinsky", 2431, 31200, System.currentTimeMillis() - 10000000
            )
        )

        // Seed Users
        users.forEach { user ->
            db.collection("users").document(user.uid).set(user)
        }

        // Seed Posts
        posts.forEach { post ->
            db.collection("posts").document(post.post_id).set(post)
            // Seed a sample comment
            val commentId = db.collection("posts").document(post.post_id).collection("comments").document().id
            val seedComment = Comment(
                comment_id = commentId,
                user_id = if (post.user_id == "nova_creator") "kai_design" else "nova_creator",
                comment_text = "This aesthetics is pure luxury. Outstanding craftsmanship!",
                created_at = System.currentTimeMillis() - 1800000
            )
            db.collection("posts").document(post.post_id).collection("comments").document(commentId).set(seedComment)
        }

        // Seed Stories
        stories.forEach { story ->
            db.collection("stories").document(story.story_id).set(story)
        }

        // Seed Reels
        reels.forEach { reel ->
            db.collection("reels").document(reel.reel_id).set(reel)
        }
    }
}
