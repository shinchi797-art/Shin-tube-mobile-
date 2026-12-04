package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.*
import com.example.data.repository.ShinTubeRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface UiAsyncState<out T> {
    data object Loading : UiAsyncState<Nothing>
    data class Success<T>(val data: T) : UiAsyncState<T>
    data class Error(val message: String) : UiAsyncState<Nothing>
}

class AppViewModel(val repo: ShinTubeRepository) : ViewModel() {

    val currentUser: StateFlow<UserProfile?> = repo.currentUserProfile

    private val _selectedCategory = MutableStateFlow("")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    val localVideos: StateFlow<List<VideoStat>> = repo.observePublicVideos(isShort = false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localShorts: StateFlow<List<VideoStat>> = repo.observePublicVideos(isShort = true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _ytTrending = MutableStateFlow<UiAsyncState<List<YouTubeVideo>>>(UiAsyncState.Loading)
    val ytTrending: StateFlow<UiAsyncState<List<YouTubeVideo>>> = _ytTrending.asStateFlow()

    private val _ytShorts = MutableStateFlow<UiAsyncState<List<YouTubeVideo>>>(UiAsyncState.Loading)
    val ytShorts: StateFlow<UiAsyncState<List<YouTubeVideo>>> = _ytShorts.asStateFlow()

    private val _giphyStickers = MutableStateFlow<UiAsyncState<List<GiphySticker>>>(UiAsyncState.Success(emptyList()))
    val giphyStickers: StateFlow<UiAsyncState<List<GiphySticker>>> = _giphyStickers.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val notifications: StateFlow<List<NotificationItem>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else repo.observeNotifications(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeLiveStreams: StateFlow<List<LiveStreamItem>> = repo.observeActiveLiveStreams()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadHomeTrending("")
    }

    fun emitMessage(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    fun selectCategory(categoryId: String) {
        _selectedCategory.value = categoryId
        loadHomeTrending(categoryId)
    }

    fun loadHomeTrending(category: String = _selectedCategory.value) {
        if (!repo.isYouTubeConfigured) {
            _ytTrending.value = UiAsyncState.Error("مفتاح YOUTUBE_API_KEY غير مُعد في لوحة الأسرار")
            return
        }
        viewModelScope.launch {
            _ytTrending.value = UiAsyncState.Loading
            runCatching { repo.getTrendingYouTube(category.ifBlank { null }) }
                .onSuccess { _ytTrending.value = UiAsyncState.Success(it) }
                .onFailure { _ytTrending.value = UiAsyncState.Error(it.message ?: "تعذر جلب فيديوهات يوتيوب") }
        }
    }

    fun loadYouTubeShorts() {
        if (!repo.isYouTubeConfigured) {
            _ytShorts.value = UiAsyncState.Error("مفتاح YOUTUBE_API_KEY غير مُعد في لوحة الأسرار")
            return
        }
        viewModelScope.launch {
            _ytShorts.value = UiAsyncState.Loading
            runCatching { repo.getYouTubeShorts() }
                .onSuccess { _ytShorts.value = UiAsyncState.Success(it) }
                .onFailure { _ytShorts.value = UiAsyncState.Error(it.message ?: "تعذر جلب الشورتس") }
        }
    }

    fun loadGiphyStickers(query: String = "") {
        if (!repo.isGiphyConfigured) {
            _giphyStickers.value = UiAsyncState.Success(emptyList())
            return
        }
        viewModelScope.launch {
            _giphyStickers.value = UiAsyncState.Loading
            runCatching { repo.getGiphyStickers(query) }
                .onSuccess { _giphyStickers.value = UiAsyncState.Success(it) }
                .onFailure { _giphyStickers.value = UiAsyncState.Error(it.message ?: "تعذر تحميل ملصقات GIPHY") }
        }
    }

    fun signIn(username: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            runCatching { repo.signIn(username, password) }
                .onSuccess {
                    emitMessage("أهلاً بك مجدداً!")
                    onSuccess()
                }
                .onFailure { emitMessage(it.message ?: "خطأ في تسجيل الدخول") }
        }
    }

    fun signUp(username: String, displayName: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            runCatching { repo.signUp(username, displayName, password) }
                .onSuccess {
                    emitMessage("تم إنشاء قناتك بنجاح 🎉")
                    onSuccess()
                }
                .onFailure { emitMessage(it.message ?: "تعذر إنشاء القناة") }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repo.signOut()
            emitMessage("تم تسجيل الخروج")
        }
    }

    fun markNotificationsRead() {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch { repo.markNotificationsRead(uid) }
    }

    fun toggleLike(videoId: String?, youtubeId: String?, isLike: Boolean) {
        val uid = currentUser.value?.id
        if (uid == null) {
            emitMessage("سجّل الدخول للتفاعل")
            return
        }
        viewModelScope.launch {
            repo.toggleLike(uid, videoId, youtubeId, isLike)
        }
    }

    fun toggleSubscription(channelId: String, onNeedAuth: () -> Unit = {}) {
        val uid = currentUser.value?.id
        if (uid == null) {
            emitMessage("سجّل الدخول أولاً")
            onNeedAuth()
            return
        }
        viewModelScope.launch {
            repo.toggleSubscription(uid, channelId)
        }
    }

    fun saveWatchLater(videoId: String?, youtubeId: String?) {
        val uid = currentUser.value?.id
        if (uid == null) {
            emitMessage("سجّل الدخول أولاً")
            return
        }
        viewModelScope.launch {
            repo.saveWatchLater(uid, videoId, youtubeId)
            emitMessage("تمت الإضافة إلى المشاهدة لاحقاً")
        }
    }

    fun removeWatchLater(videoId: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch { repo.removeWatchLater(uid, videoId) }
    }

    fun recordWatchSeconds(videoId: String?, youtubeId: String?, seconds: Int) {
        viewModelScope.launch { repo.recordWatchSeconds(videoId, youtubeId, seconds) }
    }

    fun addComment(
        videoId: String?,
        youtubeId: String?,
        parentId: String?,
        text: String,
        imageUri: Uri?,
        stickerUrl: String?,
        onDone: () -> Unit,
    ) {
        val uid = currentUser.value?.id
        if (uid == null) {
            emitMessage("سجّل الدخول للتعليق")
            return
        }
        viewModelScope.launch {
            runCatching {
                repo.addComment(uid, videoId, youtubeId, parentId, text, imageUri, stickerUrl)
            }.onSuccess {
                emitMessage("تم نشر التعليق")
                onDone()
            }.onFailure {
                emitMessage(it.message ?: "تعذر نشر التعليق")
            }
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch { repo.deleteComment(commentId) }
    }

    fun createPlaylist(title: String, isPublic: Boolean, onDone: () -> Unit) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            runCatching { repo.createPlaylist(uid, title, isPublic) }
                .onSuccess {
                    emitMessage("تم إنشاء قائمة التشغيل")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "تعذر إنشاء القائمة") }
        }
    }

    fun updateProfile(
        displayName: String,
        bio: String,
        avatarUri: Uri?,
        bannerUri: Uri?,
    ) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            runCatching { repo.updateProfile(uid, displayName, bio, avatarUri, bannerUri) }
                .onSuccess { emitMessage("تم حفظ التغييرات") }
                .onFailure { emitMessage(it.message ?: "تعذر حفظ التغييرات") }
        }
    }

    class Factory(private val repo: ShinTubeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(repo) as T
        }
    }
}
