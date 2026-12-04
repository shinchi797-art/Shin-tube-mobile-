package com.example

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import android.os.Build
import com.example.data.local.AppDatabase
import com.example.data.local.SessionPreferences
import com.example.data.remote.GiphyApiService
import com.example.data.remote.HttpClientProvider
import com.example.data.remote.SupabaseApiClient
import com.example.data.remote.YouTubeApiService
import com.example.data.repository.ShinTubeRepository

class ShinTubeApp : Application(), SingletonImageLoader.Factory {

    lateinit var repository: ShinTubeRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = AppDatabase.getInstance(this)
        val prefs = SessionPreferences(this)
        val httpClient = HttpClientProvider.client
        val youtubeApi = YouTubeApiService(httpClient)
        val giphyApi = GiphyApiService(httpClient)
        val supabaseApi = SupabaseApiClient(httpClient)
        repository = ShinTubeRepository(
            context = applicationContext,
            dao = database.shinTubeDao(),
            prefs = prefs,
            youtubeApi = youtubeApi,
            giphyApi = giphyApi,
            supabaseApi = supabaseApi,
        )
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }
}
