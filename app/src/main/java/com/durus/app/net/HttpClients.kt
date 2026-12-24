package com.durus.app.net

import com.durus.app.core.Route
import com.durus.core.gate.YoutubeGate
import java.util.concurrent.TimeUnit
import okhttp3.ConnectionPool
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient

/**
 * Every OkHttp client of the app comes from here (checked by ArchitectureTest), so every request to YouTube meets the
 * [GateInterceptor] (invariant I4). The video files themselves (googlevideo.com) and the images do not count.
 */
class HttpClients(
    gate: YoutubeGate,
    /** Tests only: everything meant for YouTube goes to this server instead. */
    fakeYoutube: HttpUrl? = null,
) {
    private val normal: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        // Whatever happens (slow server, redirects…), an answer or a failure within 25 s.
        .callTimeout(25, TimeUnit.SECONDS)
        .addInterceptor(GateInterceptor(gate))
        .apply { if (fakeYoutube != null) addInterceptor(Reroute(fakeYoutube)) }
        .build()

    /** Same, through IPv4 only, with its own connections (see [Route]). */
    val ipv4: OkHttpClient by lazy { normal.newBuilder().dns(Route.Ipv4Dns).connectionPool(ConnectionPool()).build() }

    fun of(ipv4Only: Boolean): OkHttpClient = if (ipv4Only) ipv4 else normal

    /** The client to use now. */
    val current: OkHttpClient get() = of(Route.ipv4Only)

    /** For big files (the app's update): no total limit, it only has to keep moving. */
    val files: OkHttpClient get() = current.newBuilder().callTimeout(0, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()

    private class Reroute(private val to: HttpUrl) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
            val request = chain.request()
            if (!YoutubeHosts.asks(request.url.host)) return chain.proceed(request)
            val url = request.url.newBuilder().scheme(to.scheme).host(to.host).port(to.port).build()
            return chain.proceed(request.newBuilder().url(url).build())
        }
    }
}

object YoutubeHosts {
    /** Hosts that count as "asking YouTube" (§3.6). Not googlevideo.com (the streams) nor ytimg.com (the images). */
    fun asks(host: String): Boolean = host == "youtubei.googleapis.com" || host == "youtu.be" ||
        listOf("youtube.com", "youtube-nocookie.com").any { host == it || host.endsWith(".$it") }
}
