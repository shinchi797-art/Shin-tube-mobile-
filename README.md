# Shin Tube (Android)

Native Android rewrite of **Shin Tube** built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **DataStore**, **Media3 ExoPlayer**, **CameraX**, **Coil 3**, and **Ktor**.

## Features

- **Arabic RTL Experience**: Dark cinema Material 3 theme (`LayoutDirection.Rtl`) with bundled Cairo typography (`res/font/cairo.ttf`).
- **Home, Trending & Search**: Category filters (`الكل`, `موسيقى`, `ألعاب`, `رياضة`, `ترفيه`, `أخبار`, `تقنية`, `مدونات`), community videos, and YouTube Data API v3 trending & search (`SA`).
- **Shorts**: Vertical swipeable `VerticalPager` supporting both YouTube Shorts and Shin Tube shorts with looping ExoPlayer / YouTube WebView playback.
- **Video Watch & YouTube Watch**: Native Media3 ExoPlayer and YouTube embed player, watch-time tracking, likes/dislikes, Watch Later, playlists, threaded comments & replies with Photo Picker media, GIPHY stickers, built-in emoji stickers, and subscriber-gated channel stickers & `:emoji:` tokens.
- **Channels & Community**: Channel banner, avatar, verified badge, subscriptions, community posts with image attachments and likes, plus YouTube channel pages.
- **Direct Messages**: Conversations and private messaging with text, Photo Picker image/video attachments, and stickers.
- **Content Studio & Stickers Manager**: Upload local videos/thumbnails or YouTube links, manage channel videos, and upload custom channel stickers/`:emoji:` tokens.
- **Live Streaming**: Active live streams list, CameraX preview broadcaster with camera/mic controls, and stream viewer.
- **Super Admin Panel**: User verification, subscriber & view bonuses, moderator management, notifications, and content/chat moderation.

## Configuration (Secrets Panel in AI Studio)

Set any of the following optional keys in the **Secrets panel in AI Studio** (do not use `local.properties`):

- `YOUTUBE_API_KEY`: Enables live YouTube Data API v3 trending, search, video details, comments, and channels.
- `GIPHY_API_KEY`: Enables GIPHY sticker discovery in comments and messages.
- `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY`: Connects authentication, feeds, comments, messages, posts, stickers, and live streams to your Supabase backend. When omitted, the app runs seamlessly against local Room + DataStore persistence.

## Limitations vs Web Original

- **Live Broadcasting**: Uses local CameraX preview and stream status persistence rather than multi-peer WebRTC signaling over a browser relay.
- **YouTube OAuth**: Uses standard YouTube Data API v3 key queries and public embed playback rather than browser Google OAuth.
