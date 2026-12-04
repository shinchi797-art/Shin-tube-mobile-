package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object TrendingRoute
@Serializable data object ShortsRoute
@Serializable data object SubscriptionsRoute
@Serializable data object LibraryRoute
@Serializable data object HistoryRoute
@Serializable data object LikedRoute
@Serializable data object WatchLaterRoute
@Serializable data class MessagesRoute(val peerId: String? = null)
@Serializable data class LiveRoute(val streamId: String? = null)
@Serializable data object StickersRoute
@Serializable data object StudioRoute
@Serializable data class SearchRoute(val query: String = "")
@Serializable data class WatchRoute(val videoId: String)
@Serializable data class YouTubeWatchRoute(val youtubeId: String)
@Serializable data class ChannelRoute(val username: String)
@Serializable data class YouTubeChannelRoute(val channelId: String)
@Serializable data object SettingsRoute
@Serializable data object AuthRoute
@Serializable data object AdminRoute
