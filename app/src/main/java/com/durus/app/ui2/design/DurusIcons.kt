package com.durus.app.ui2.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The line icons of the mockup (docs/refonte/maquette/app.js, ICONS), 24 × 24, each made when it is first drawn.
 * `mirrored`: turned around when the interface is in Arabic.
 */
object DurusIcons {
    val Today by icon("today", line("M7 5h10a3 3 0 0 1 3 3v9a3 3 0 0 1 -3 3h-10a3 3 0 0 1 -3 -3v-9a3 3 0 0 1 3 -3z"), line("M8 3v4M16 3v4M4 10h16"), dot("M10.6 15a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0 -2.8 0z"))
    val Explore by icon("compass", line("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z"), line("M15.5 8.5l-2 5-5 2 2-5z"))
    val Words by icon("cards", line("M9.5 4h8a2.5 2.5 0 0 1 2.5 2.5v11a2.5 2.5 0 0 1 -2.5 2.5h-8a2.5 2.5 0 0 1 -2.5 -2.5v-11a2.5 2.5 0 0 1 2.5 -2.5z"), line("M4 7.5v10A2.5 2.5 0 0 0 6.5 20"), line("M11 10h5M11 14h3"), mirrored = true)
    val Thread by icon("fil", line("M4 5.5a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z"), line("M4 18.5a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z"), line("M6 7.5v9M11.5 5.5H20M11.5 12H17M11.5 18.5H20"), mirrored = true)
    val Play by icon("play", line("M8 5.5v13a1 1 0 0 0 1.5.86l11-6.5a1 1 0 0 0 0-1.72l-11-6.5A1 1 0 0 0 8 5.5z"))
    val PlayFilled by icon("playFilled", full("M8 5.5v13a1 1 0 0 0 1.5.86l11-6.5a1 1 0 0 0 0-1.72l-11-6.5A1 1 0 0 0 8 5.5z"))
    val Pause by icon("pause", line("M7.5 5h2a1 1 0 0 1 1 1v12a1 1 0 0 1 -1 1h-2a1 1 0 0 1 -1 -1v-12a1 1 0 0 1 1 -1z"), line("M14.5 5h2a1 1 0 0 1 1 1v12a1 1 0 0 1 -1 1h-2a1 1 0 0 1 -1 -1v-12a1 1 0 0 1 1 -1z"))
    val PauseFilled by icon("pauseFilled", full("M7.5 5h2a1 1 0 0 1 1 1v12a1 1 0 0 1 -1 1h-2a1 1 0 0 1 -1 -1v-12a1 1 0 0 1 1 -1z"), full("M14.5 5h2a1 1 0 0 1 1 1v12a1 1 0 0 1 -1 1h-2a1 1 0 0 1 -1 -1v-12a1 1 0 0 1 1 -1z"))
    val Keep by icon("keep", line("M7 4h10a1 1 0 0 1 1 1v15l-6-4-6 4V5a1 1 0 0 1 1-1z"))
    val KeepFilled by icon("keepFilled", full("M7 4h10a1 1 0 0 1 1 1v15l-6-4-6 4V5a1 1 0 0 1 1-1z"))
    val Calendar by icon("cal", line("M7 5h10a3 3 0 0 1 3 3v9a3 3 0 0 1 -3 3h-10a3 3 0 0 1 -3 -3v-9a3 3 0 0 1 3 -3z"), line("M8 3v4M16 3v4M4 10h16"))
    val Download by icon("dl", line("M12 4v11M7.5 11l4.5 4.5 4.5-4.5M5 20h14"))
    val Share by icon("share", line("M12 15V4M8 7.5L12 3.5l4 4M6 11H5a1 1 0 0 0-1 1v7a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-7a1 1 0 0 0-1-1h-1"))
    val SmallWindow by icon("pip", line("M5.5 5h13a2.5 2.5 0 0 1 2.5 2.5v9a2.5 2.5 0 0 1 -2.5 2.5h-13a2.5 2.5 0 0 1 -2.5 -2.5v-9a2.5 2.5 0 0 1 2.5 -2.5z"), dot("M13 11.5h4.5a1 1 0 0 1 1 1v3a1 1 0 0 1 -1 1h-4.5a1 1 0 0 1 -1 -1v-3a1 1 0 0 1 1 -1z"))
    val Settings by icon("gear", line("M4 7h9M19 7h1M4 17h1M11 17h9"), line("M13.5 7a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0z"), line("M5.5 17a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0z"))
    val Check by icon("check", line("M5 12.5l4.5 4.5L19 7.5"))
    val Verified by icon("ok", line("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z"), line("M8 12.5l3 3 5-6"))
    val Right by icon("right", line("M9 5l7 7-7 7"), mirrored = true)
    val Down by icon("down", line("M5 9l7 7 7-7"))
    val Back by icon("back", line("M19 12H5M11 6l-6 6 6 6"), mirrored = true)
    val Close by icon("x", line("M6 6l12 12M18 6L6 18"))
    val Eye by icon("eye", line("M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z"), line("M9.25 12a2.75 2.75 0 1 0 5.5 0a2.75 2.75 0 1 0 -5.5 0z"))
    val EyeOff by icon("eyeOff", line("M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z"), line("M9.25 12a2.75 2.75 0 1 0 5.5 0a2.75 2.75 0 1 0 -5.5 0z"), line("M4.500 4l15 16"))
    val Ear by icon("ear", line("M6.500 9.500a5.500 5.500 0 0 1 11 0c0 4.500-4 4.700-4 8a3 3 0 0 1-5.700 1.300"), line("M9.500 9.500a2.500 2.500 0 0 1 5 0c0 1.800-2 2.200-2 4"))
    /** « Reculer »: the same in Arabic. */
    val Undo by icon("undo", line("M8.500 5L4 9.500l4.500 4.500"), line("M4.500 9.500h9.500a5.500 5.500 0 0 1 0 11H9.500"))
    val Arabic by icon("lang", line("M4 6h9M8.5 4v2M11 6c-.6 3.6-3 6.300-6.500 8M6.500 9.500c1 2 3 3.800 5 4.500M13 20l4-9 4 9M14.500 17h5"))
    val Clock by icon("clock", line("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z"), line("M12 7v5.500l3.500 2"))
    val Book by icon("book", line("M5 4.500h10.500A2.500 2.500 0 0 1 18 7v13H7.500A2.500 2.500 0 0 1 5 17.500v-13z"), line("M5 17.500A2.500 2.500 0 0 1 7.500 15H18"), mirrored = true)
    val Search by icon("search", line("M4.5 11a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0z"), line("M16 16l4.500 4.500"))
    val NoNetwork by icon("off", line("M3 3l18 18M8.500 16.500a5 5 0 0 1 7 0M5.500 13a9 9 0 0 1 3.300-2.200M2.500 9.500a14 14 0 0 1 3-2.300M10 5.200a14 14 0 0 1 11.500 4.300M14.500 10.300a9 9 0 0 1 4 2.700"), dot("M11 20a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z"))
    val Retry by icon("retry", line("M4 12a8 8 0 0 1 13.700-5.600L20 8.500M20 4v4.500h-4.500M20 12a8 8 0 0 1-13.700 5.600L4 15.500M4 20v-4.500h4.500"))
    val Lock by icon("lock", line("M7.5 10.5h9a2.5 2.5 0 0 1 2.5 2.5v4.5a2.5 2.5 0 0 1 -2.5 2.5h-9a2.5 2.5 0 0 1 -2.5 -2.5v-4.5a2.5 2.5 0 0 1 2.5 -2.5z"), line("M8 10.500V8a4 4 0 0 1 8 0v2.500"))
    val Star by icon("star", line("M12 3.500l2.600 5.300 5.900.9-4.300 4.100 1 5.800-5.200-2.700-5.200 2.700 1-5.800L3.500 9.700l5.900-.9z"))
    val Scale by icon("scale", line("M12 4v16M7 20h10M5 7h14M5 7l-2.500 6a3 3 0 0 0 5 0L5 7zM19 7l-2.500 6a3 3 0 0 0 5 0L19 7z"))
    val Heart by icon("heart", line("M12 20s-7.500-4.500-7.500-10A4.300 4.300 0 0 1 12 7.500 4.300 4.300 0 0 1 19.500 10c0 5.500-7.500 10-7.500 10z"))
    val Leaf by icon("leaf", line("M5 19c0-9 5-14 15-14 0 10-5 15-14 15M5 19c2-5 5-8 9-10"))
    val Mic by icon("mic", line("M12 3.5h0a3 3 0 0 1 3 3v4.5a3 3 0 0 1 -3 3h0a3 3 0 0 1 -3 -3v-4.5a3 3 0 0 1 3 -3z"), line("M5.500 11.500a6.500 6.500 0 0 0 13 0M12 18v2.500"))
    val Wave by icon("wave", line("M4 10v4M8 7v10M12 4.500v15M16 8v8M20 10.500v3"))
    val Next by icon("next", line("M6 5.500v13l10-6.500zM18.500 5v14"), mirrored = true)
    val Sun by icon("sun", line("M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z"), line("M12 2.500v2M12 19.500v2M2.500 12h2M19.500 12h2M5.300 5.300l1.400 1.400M17.300 17.300l1.400 1.400M5.300 18.700l1.400-1.400M17.300 6.700l1.400-1.400"))
    val Text by icon("text", line("M4 18l4.500-11L13 18M5.500 14.500h6M15 18l3-7 3 7M16 16h4"))
    val Bell by icon("bell", line("M6 16.500V11a6 6 0 0 1 12 0v5.500l1.500 2h-15zM10 20.500a2.200 2.200 0 0 0 4 0"))
    val Trash by icon("trash", line("M5 7h14M10 7V4.500h4V7M7 7l1 13h8l1-13"))
    val Link by icon("link", line("M14 5h5v5M19 5l-8 8M17 14v4.500a1.500 1.500 0 0 1-1.500 1.500h-10A1.500 1.500 0 0 1 4 18.500v-10A1.500 1.500 0 0 1 5.500 7H10"))
    val Up by icon("up", line("M12 20V6M6.500 11.500L12 6l5.500 5.500M5 3.500h14"))
    val Layers by icon("layers", line("M12 4l8.500 4.500L12 13 3.500 8.500zM3.500 12.500L12 17l8.500-4.500M3.500 16.500L12 21l8.500-4.500"))
    val Grid by icon("grid", line("M5.5 4h3.5a1.5 1.5 0 0 1 1.5 1.5v3.5a1.5 1.5 0 0 1 -1.5 1.5h-3.5a1.5 1.5 0 0 1 -1.5 -1.5v-3.5a1.5 1.5 0 0 1 1.5 -1.5z"), line("M15 4h3.5a1.5 1.5 0 0 1 1.5 1.5v3.5a1.5 1.5 0 0 1 -1.5 1.5h-3.5a1.5 1.5 0 0 1 -1.5 -1.5v-3.5a1.5 1.5 0 0 1 1.5 -1.5z"), line("M5.5 13.5h3.5a1.5 1.5 0 0 1 1.5 1.5v3.5a1.5 1.5 0 0 1 -1.5 1.5h-3.5a1.5 1.5 0 0 1 -1.5 -1.5v-3.5a1.5 1.5 0 0 1 1.5 -1.5z"), line("M15 13.5h3.5a1.5 1.5 0 0 1 1.5 1.5v3.5a1.5 1.5 0 0 1 -1.5 1.5h-3.5a1.5 1.5 0 0 1 -1.5 -1.5v-3.5a1.5 1.5 0 0 1 1.5 -1.5z"))
    val Filter by icon("filtre", line("M4 7h16M7 12h10M10 17h4"))
    val Prayer by icon("tapis", line("M7.5 3.5h9a1.5 1.5 0 0 1 1.5 1.5v14a1.5 1.5 0 0 1 -1.5 1.5h-9a1.5 1.5 0 0 1 -1.5 -1.5v-14a1.5 1.5 0 0 1 1.5 -1.5z"), line("M9 17.500V11c0-2 1.500-3 3-4.500 1.500 1.500 3 2.500 3 4.500v6.500z"))
    val OpenBook by icon("ouvert", line("M12 6.500C10 5 7 4.500 3.500 5v13c3.500-.5 6.500 0 8.500 1.500 2-1.500 5-2 8.500-1.500V5C17 4.500 14 5 12 6.500zM12 6.500v13"), mirrored = true)
    val Path by icon("route", line("M4 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z"), line("M16 6a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z"), line("M8 18h7a3 3 0 0 0 0-6H9a3 3 0 0 1 0-6h7"))
    val Home by icon("maison", line("M4 11.500L12 5l8 6.500M6 10v9.500h12V10M10 19.500V14h4v5.500"))
    val Horizon by icon("horizon", line("M3 18.500h18M6.500 18.500a5.500 5.500 0 0 1 11 0M12 6V3.500M5 9.500L3.500 8M19 9.500L20.500 8"))
    val Leave by icon("sortie", line("M14 4.500H6.500A1.500 1.500 0 0 0 5 6v12a1.500 1.500 0 0 0 1.500 1.500H14M10 12h10M16.500 8.500L20 12l-3.500 3.500"), mirrored = true)
    val Short by icon("court", line("M9.5 3h5a2.5 2.5 0 0 1 2.5 2.5v13a2.5 2.5 0 0 1 -2.5 2.5h-5a2.5 2.5 0 0 1 -2.5 -2.5v-13a2.5 2.5 0 0 1 2.5 -2.5z"), line("M11 9.500v5l3.500-2.500z"))
    val Pen by icon("savant", line("M4 20l1-4L16 5l3 3L8 19zM13.500 7.500l3 3M12 20h8"), mirrored = true)
    val Shuffle by icon("hasard", line("M3.500 7H7l9 10h4.500M3.500 17H7l2.500-2.800M13 9.800L16 7h4.500M18 4.500L20.500 7 18 9.500M18 14.500l2.500 2.500-2.500 2.500"))
    val Sound by icon("son", line("M4 9.500v5h3.500L12 18.500v-13L7.500 9.500zM15.500 9a4.200 4.200 0 0 1 0 6M18 6.500a8 8 0 0 1 0 11"))
    val Repeat by icon("boucle", line("M17 3.500L20 6.500l-3 3M20 6.500H8a4 4 0 0 0-4 4V12M7 20.500l-3-3 3-3M4 17.500h12a4 4 0 0 0 4-4V12"))
    val Cloud by icon("nuage", line("M7 18.500a4 4 0 0 1-.5-8 5.500 5.500 0 0 1 10.600-1A4.500 4.500 0 0 1 17 18.500z"))
    val CloudOff by icon("nuageoff", line("M7 18.500a4 4 0 0 1-.5-8c.2-.8.6-1.500 1-2.100M10.500 6.200a5.500 5.500 0 0 1 6.600 3.300 4.500 4.500 0 0 1 3 7.300M16 18.500H7M4 4l16 16"))
    val Crescent by icon("croissant", line("M19 14.500A8 8 0 1 1 10 4.500a6.500 6.500 0 0 0 9 10z"))
    val Swipe by icon("glisse", line("M4 12h15M14 7l5 5-5 5M4 8v8"), mirrored = true)
    val Copy by icon("copy", line("M10.5 8h7a2.5 2.5 0 0 1 2.5 2.5v7a2.5 2.5 0 0 1 -2.5 2.5h-7a2.5 2.5 0 0 1 -2.5 -2.5v-7a2.5 2.5 0 0 1 2.5 -2.5z"), line("M16 8V6.500A2.500 2.500 0 0 0 13.500 4h-7A2.500 2.500 0 0 0 4 6.500v7A2.500 2.500 0 0 0 6.500 16H8"))
}

private class Part(val path: String, val stroke: Boolean, val fill: Boolean)
private fun line(path: String) = Part(path, stroke = true, fill = false)
private fun dot(path: String) = Part(path, stroke = false, fill = true)
private fun full(path: String) = Part(path, stroke = true, fill = true)

private fun icon(name: String, vararg parts: Part, mirrored: Boolean = false): Lazy<ImageVector> = lazy(LazyThreadSafetyMode.NONE) {
    val ink = SolidColor(Color.Black)
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = mirrored).apply {
        for (p in parts) addPath(
            addPathNodes(p.path), fill = if (p.fill) ink else null, stroke = if (p.stroke) ink else null,
            strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        )
    }.build()
}
