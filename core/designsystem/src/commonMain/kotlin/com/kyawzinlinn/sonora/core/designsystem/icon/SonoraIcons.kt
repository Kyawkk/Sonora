package com.kyawzinlinn.sonora.core.designsystem.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Unified, modern SF-Symbols / Lucide-inspired vector icon set (1.6f sleek stroke weight)
 * shared across Android, iOS, and Desktop for navigation, Settings, and Now Playing.
 */
object SonoraIcons {
    private val Ink = SolidColor(Color.Black)
    private const val STROKE = 1.6f

    // --- Navigation ------------------------------------------------------------------------

    val HomeFilled: ImageVector by lazy {
        vector("SonoraHomeFilled") {
            path(fill = Ink, pathFillType = PathFillType.EvenOdd) {
                // Modern Apple-Music / SF-Symbols style curved-eave home with pill doorway
                moveTo(10.65f, 3.25f)
                curveTo(11.44f, 2.62f, 12.56f, 2.62f, 13.35f, 3.25f)
                lineTo(20.15f, 8.68f)
                curveTo(20.69f, 9.11f, 21.0f, 9.76f, 21.0f, 10.45f)
                verticalLineTo(18.25f)
                curveTo(21.0f, 19.77f, 19.77f, 21.0f, 18.25f, 21.0f)
                horizontalLineTo(5.75f)
                curveTo(4.23f, 21.0f, 3.0f, 19.77f, 3.0f, 18.25f)
                verticalLineTo(10.45f)
                curveTo(3.0f, 9.76f, 3.31f, 9.11f, 3.85f, 8.68f)
                close()
                moveTo(10.35f, 14.5f)
                curveTo(10.35f, 13.59f, 11.09f, 12.85f, 12.0f, 12.85f)
                curveTo(12.91f, 12.85f, 13.65f, 13.59f, 13.65f, 14.5f)
                verticalLineTo(18.1f)
                curveTo(13.65f, 18.55f, 13.28f, 18.9f, 12.85f, 18.9f)
                horizontalLineTo(11.15f)
                curveTo(10.72f, 18.9f, 10.35f, 18.55f, 10.35f, 18.1f)
                close()
            }
        }
    }

    val HomeOutlined: ImageVector by lazy {
        vector("SonoraHomeOutlined") {
            strokePath(width = STROKE) {
                moveTo(3.25f, 10.4f)
                curveTo(3.25f, 9.75f, 3.55f, 9.13f, 4.06f, 8.72f)
                lineTo(10.7f, 3.42f)
                curveTo(11.46f, 2.81f, 12.54f, 2.81f, 13.3f, 3.42f)
                lineTo(19.94f, 8.72f)
                curveTo(20.45f, 9.13f, 20.75f, 9.75f, 20.75f, 10.4f)
                verticalLineTo(18.1f)
                curveTo(20.75f, 19.56f, 19.56f, 20.75f, 18.1f, 20.75f)
                horizontalLineTo(5.9f)
                curveTo(4.44f, 20.75f, 3.25f, 19.56f, 3.25f, 18.1f)
                close()
                // Floating pill doorway
                moveTo(12.0f, 13.5f)
                verticalLineTo(17.25f)
            }
        }
    }

    val SearchBold: ImageVector by lazy {
        vector("SonoraSearchBold") {
            strokePath(width = 2.15f) {
                moveTo(10.75f, 3.75f)
                arcTo(7.0f, 7.0f, 0f, true, true, 10.74f, 3.75f)
                moveTo(16.1f, 16.1f)
                lineTo(20.25f, 20.25f)
            }
            strokePath(width = 1.45f) {
                moveTo(7.45f, 8.35f)
                curveTo(8.15f, 7.15f, 9.4f, 6.4f, 10.75f, 6.4f)
            }
        }
    }

    val SearchOutlined: ImageVector by lazy {
        vector("SonoraSearchOutlined") {
            strokePath(width = STROKE) {
                moveTo(10.75f, 3.75f)
                arcTo(7.0f, 7.0f, 0f, true, true, 10.74f, 3.75f)
                moveTo(16.1f, 16.1f)
                lineTo(20.25f, 20.25f)
            }
            strokePath(width = 1.35f) {
                moveTo(7.45f, 8.35f)
                curveTo(8.15f, 7.15f, 9.4f, 6.4f, 10.75f, 6.4f)
            }
        }
    }

    val Radio: ImageVector by lazy {
        vector("SonoraRadio") {
            strokePath(width = STROKE) {
                // Center transmitter dot + dual symmetrical broadcast arcs
                moveTo(12.0f, 11.25f)
                arcTo(0.75f, 0.75f, 0f, true, true, 11.99f, 11.25f)
                moveTo(8.6f, 15.4f)
                curveTo(6.72f, 13.52f, 6.72f, 10.48f, 8.6f, 8.6f)
                moveTo(15.4f, 8.6f)
                curveTo(17.28f, 10.48f, 17.28f, 13.52f, 15.4f, 15.4f)
                moveTo(5.7f, 18.3f)
                curveTo(2.22f, 14.82f, 2.22f, 9.18f, 5.7f, 5.7f)
                moveTo(18.3f, 5.7f)
                curveTo(21.78f, 9.18f, 21.78f, 14.82f, 18.3f, 18.3f)
            }
        }
    }

    val TrendingUp: ImageVector by lazy {
        vector("SonoraTrendingUp") {
            strokePath(width = STROKE) {
                moveTo(21.0f, 7.5f)
                lineTo(13.5f, 15.0f)
                lineTo(9.25f, 10.75f)
                lineTo(3.0f, 17.0f)
                moveTo(15.75f, 7.5f)
                horizontalLineTo(21.0f)
                verticalLineTo(12.75f)
            }
        }
    }

    val OfflineReady: ImageVector by lazy {
        vector("SonoraOfflineReady") {
            strokePath(width = STROKE) {
                moveTo(12.0f, 2.75f)
                arcTo(9.25f, 9.25f, 0f, true, true, 11.99f, 2.75f)
                moveTo(8.25f, 12.2f)
                lineTo(10.8f, 14.75f)
                lineTo(15.85f, 9.7f)
            }
        }
    }

    val LibraryFilled: ImageVector by lazy {
        vector("SonoraLibraryFilled") {
            // Stacked album cards with crisp play/music-note cutout on the front card
            strokePath(width = STROKE) {
                moveTo(7.25f, 3.5f)
                horizontalLineTo(16.75f)
                moveTo(5.25f, 6.25f)
                horizontalLineTo(18.75f)
            }
            path(fill = Ink, pathFillType = PathFillType.EvenOdd) {
                moveTo(6.2f, 9.0f)
                horizontalLineTo(17.8f)
                curveTo(19.29f, 9.0f, 20.5f, 10.21f, 20.5f, 11.7f)
                verticalLineTo(18.3f)
                curveTo(20.5f, 19.79f, 19.29f, 21.0f, 17.8f, 21.0f)
                horizontalLineTo(6.2f)
                curveTo(4.71f, 21.0f, 3.5f, 19.79f, 3.5f, 18.3f)
                verticalLineTo(11.7f)
                curveTo(3.5f, 10.21f, 4.71f, 9.0f, 6.2f, 9.0f)
                close()
                // Cutout play glyph inside front album card
                moveTo(10.35f, 12.6f)
                curveTo(10.35f, 12.02f, 10.98f, 11.66f, 11.48f, 11.96f)
                lineTo(15.25f, 14.36f)
                curveTo(15.72f, 14.66f, 15.72f, 15.34f, 15.25f, 15.64f)
                lineTo(11.48f, 18.04f)
                curveTo(10.98f, 18.34f, 10.35f, 17.98f, 10.35f, 17.4f)
                close()
            }
        }
    }

    val LibraryOutlined: ImageVector by lazy {
        vector("SonoraLibraryOutlined") {
            // Modern stacked album-collection outline with play triangle inside
            strokePath(width = STROKE) {
                moveTo(7.25f, 3.5f)
                horizontalLineTo(16.75f)
                moveTo(5.25f, 6.25f)
                horizontalLineTo(18.75f)
                moveTo(6.2f, 9.25f)
                horizontalLineTo(17.8f)
                curveTo(19.15f, 9.25f, 20.25f, 10.35f, 20.25f, 11.7f)
                verticalLineTo(18.3f)
                curveTo(20.25f, 19.65f, 19.15f, 20.75f, 17.8f, 20.75f)
                horizontalLineTo(6.2f)
                curveTo(4.85f, 20.75f, 3.75f, 19.65f, 3.75f, 18.3f)
                verticalLineTo(11.7f)
                curveTo(3.75f, 10.35f, 4.85f, 9.25f, 6.2f, 9.25f)
                close()
                // Inner play glyph
                moveTo(10.5f, 12.8f)
                lineTo(14.5f, 15.0f)
                lineTo(10.5f, 17.2f)
                close()
            }
        }
    }

    val SettingsOutlined: ImageVector by lazy {
        vector("SonoraSettingsOutlined") {
            // Symmetric 6-lobe precision gear centered at (12, 12) + center ring
            strokePath(width = STROKE) {
                moveTo(12.0f, 9.0f)
                arcTo(3.0f, 3.0f, 0f, true, true, 11.99f, 9.0f)
                moveTo(9.97f, 2.92f)
                quadTo(12.00f, 2.15f, 14.03f, 2.92f)
                lineTo(15.35f, 6.20f)
                lineTo(18.85f, 5.70f)
                quadTo(20.53f, 7.08f, 20.87f, 9.22f)
                lineTo(18.70f, 12.00f)
                lineTo(20.87f, 14.78f)
                quadTo(20.53f, 16.93f, 18.85f, 18.30f)
                lineTo(15.35f, 17.80f)
                lineTo(14.03f, 21.08f)
                quadTo(12.00f, 21.85f, 9.97f, 21.08f)
                lineTo(8.65f, 17.80f)
                lineTo(5.15f, 18.30f)
                quadTo(3.47f, 16.93f, 3.13f, 14.78f)
                lineTo(5.30f, 12.00f)
                lineTo(3.13f, 9.22f)
                quadTo(3.47f, 7.07f, 5.15f, 5.70f)
                lineTo(8.65f, 6.20f)
                close()
            }
        }
    }

    val SettingsFilled: ImageVector by lazy {
        vector("SonoraSettingsFilled") {
            path(fill = Ink, pathFillType = PathFillType.EvenOdd) {
                moveTo(9.97f, 2.92f)
                quadTo(12.00f, 2.15f, 14.03f, 2.92f)
                lineTo(15.35f, 6.20f)
                lineTo(18.85f, 5.70f)
                quadTo(20.53f, 7.08f, 20.87f, 9.22f)
                lineTo(18.70f, 12.00f)
                lineTo(20.87f, 14.78f)
                quadTo(20.53f, 16.93f, 18.85f, 18.30f)
                lineTo(15.35f, 17.80f)
                lineTo(14.03f, 21.08f)
                quadTo(12.00f, 21.85f, 9.97f, 21.08f)
                lineTo(8.65f, 17.80f)
                lineTo(5.15f, 18.30f)
                quadTo(3.47f, 16.93f, 3.13f, 14.78f)
                lineTo(5.30f, 12.00f)
                lineTo(3.13f, 9.22f)
                quadTo(3.47f, 7.07f, 5.15f, 5.70f)
                lineTo(8.65f, 6.20f)
                close()
                moveTo(12.0f, 9.0f)
                arcTo(3.0f, 3.0f, 0f, true, false, 12.01f, 9.0f)
                close()
            }
        }
    }

    // --- Player & Transport ----------------------------------------------------------------

    val Play: ImageVector by lazy {
        vector("SonoraPlay") {
            path(fill = Ink) {
                moveTo(7.5f, 5.1f)
                curveTo(7.5f, 4.0f, 8.68f, 3.32f, 9.62f, 3.88f)
                lineTo(19.4f, 9.78f)
                curveTo(20.32f, 10.33f, 20.32f, 11.67f, 19.4f, 12.22f)
                lineTo(9.62f, 18.12f)
                curveTo(8.68f, 18.68f, 7.5f, 18.0f, 7.5f, 16.9f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        vector("SonoraPause") {
            path(fill = Ink) {
                moveTo(6.5f, 4.8f)
                curveTo(6.5f, 4.08f, 7.08f, 3.5f, 7.8f, 3.5f)
                horizontalLineTo(9.2f)
                curveTo(9.92f, 3.5f, 10.5f, 4.08f, 10.5f, 4.8f)
                verticalLineTo(19.2f)
                curveTo(10.5f, 19.92f, 9.92f, 20.5f, 9.2f, 20.5f)
                horizontalLineTo(7.8f)
                curveTo(7.08f, 20.5f, 6.5f, 19.92f, 6.5f, 19.2f)
                close()
                moveTo(13.5f, 4.8f)
                curveTo(13.5f, 4.08f, 14.08f, 3.5f, 14.8f, 3.5f)
                horizontalLineTo(16.2f)
                curveTo(16.92f, 3.5f, 17.5f, 4.08f, 17.5f, 4.8f)
                verticalLineTo(19.2f)
                curveTo(17.5f, 19.92f, 16.92f, 20.5f, 16.2f, 20.5f)
                horizontalLineTo(14.8f)
                curveTo(14.08f, 20.5f, 13.5f, 19.92f, 13.5f, 19.2f)
                close()
            }
        }
    }

    val SkipNext: ImageVector by lazy {
        vector("SonoraSkipNext") {
            path(fill = Ink) {
                moveTo(5.0f, 6.2f)
                curveTo(5.0f, 5.25f, 6.02f, 4.66f, 6.84f, 5.14f)
                lineTo(15.6f, 10.94f)
                curveTo(16.38f, 11.45f, 16.38f, 12.55f, 15.6f, 13.06f)
                lineTo(6.84f, 18.86f)
                curveTo(6.02f, 19.34f, 5.0f, 18.75f, 5.0f, 17.8f)
                close()
            }
            strokePath(width = 2.2f) {
                moveTo(18.5f, 5.5f)
                verticalLineTo(18.5f)
            }
        }
    }

    val SkipPrevious: ImageVector by lazy {
        vector("SonoraSkipPrevious") {
            path(fill = Ink) {
                moveTo(19.0f, 6.2f)
                curveTo(19.0f, 5.25f, 17.98f, 4.66f, 17.16f, 5.14f)
                lineTo(8.4f, 10.94f)
                curveTo(7.62f, 11.45f, 7.62f, 12.55f, 8.4f, 13.06f)
                lineTo(17.16f, 18.86f)
                curveTo(17.98f, 19.34f, 19.0f, 18.75f, 19.0f, 17.8f)
                close()
            }
            strokePath(width = 2.2f) {
                moveTo(5.5f, 5.5f)
                verticalLineTo(18.5f)
            }
        }
    }

    val HeartFilled: ImageVector by lazy {
        vector("SonoraHeartFilled") {
            path(fill = Ink) {
                moveTo(12.0f, 20.6f)
                curveTo(12.0f, 20.6f, 3.2f, 15.1f, 3.2f, 8.9f)
                curveTo(3.2f, 5.9f, 5.5f, 3.7f, 8.3f, 3.7f)
                curveTo(10.0f, 3.7f, 11.4f, 4.6f, 12.0f, 5.7f)
                curveTo(12.6f, 4.6f, 14.0f, 3.7f, 15.7f, 3.7f)
                curveTo(18.5f, 3.7f, 20.8f, 5.9f, 20.8f, 8.9f)
                curveTo(20.8f, 15.1f, 12.0f, 20.6f, 12.0f, 20.6f)
                close()
            }
        }
    }

    val HeartOutlined: ImageVector by lazy {
        vector("SonoraHeartOutlined") {
            strokePath {
                moveTo(12.0f, 20.2f)
                curveTo(12.0f, 20.2f, 3.5f, 14.9f, 3.5f, 8.9f)
                curveTo(3.5f, 6.1f, 5.65f, 4.0f, 8.3f, 4.0f)
                curveTo(9.95f, 4.0f, 11.35f, 4.85f, 12.0f, 6.0f)
                curveTo(12.65f, 4.85f, 14.05f, 4.0f, 15.7f, 4.0f)
                curveTo(18.35f, 4.0f, 20.5f, 6.1f, 20.5f, 8.9f)
                curveTo(20.5f, 14.9f, 12.0f, 20.2f, 12.0f, 20.2f)
                close()
            }
        }
    }

    val LyricsBubble: ImageVector by lazy {
        vector("SonoraLyricsBubble") {
            strokePath {
                moveTo(5.0f, 4.5f)
                horizontalLineTo(19.0f)
                curveTo(20.1f, 4.5f, 21.0f, 5.4f, 21.0f, 6.5f)
                verticalLineTo(15.0f)
                curveTo(21.0f, 16.1f, 20.1f, 17.0f, 19.0f, 17.0f)
                horizontalLineTo(9.0f)
                lineTo(4.5f, 20.5f)
                verticalLineTo(17.0f)
                curveTo(3.67f, 17.0f, 3.0f, 16.33f, 3.0f, 15.5f)
                verticalLineTo(6.5f)
                curveTo(3.0f, 5.4f, 3.9f, 4.5f, 5.0f, 4.5f)
                close()
                moveTo(7.5f, 9.2f)
                horizontalLineTo(16.5f)
                moveTo(7.5f, 12.6f)
                horizontalLineTo(13.5f)
            }
        }
    }

    val QueueStack: ImageVector by lazy {
        vector("SonoraQueueStack") {
            strokePath {
                moveTo(4.0f, 6.5f)
                horizontalLineTo(20.0f)
                moveTo(4.0f, 12.0f)
                horizontalLineTo(14.5f)
                moveTo(4.0f, 17.5f)
                horizontalLineTo(12.0f)
            }
            path(fill = Ink) {
                moveTo(16.2f, 13.5f)
                curveTo(16.2f, 12.88f, 16.88f, 12.5f, 17.4f, 12.82f)
                lineTo(20.7f, 14.85f)
                curveTo(21.2f, 15.16f, 21.2f, 15.88f, 20.7f, 16.19f)
                lineTo(17.4f, 18.22f)
                curveTo(16.88f, 18.54f, 16.2f, 18.16f, 16.2f, 17.54f)
                close()
            }
        }
    }

    // --- Settings Row Icons (Sleek 1.6f stroke) --------------------------------------------

    val Appearance: ImageVector by lazy {
        vector("SonoraAppearance") {
            strokePath {
                moveTo(12.0f, 3.25f)
                arcTo(8.75f, 8.75f, 0f, true, false, 20.75f, 12.0f)
                curveTo(20.75f, 10.6f, 19.6f, 9.75f, 18.25f, 9.75f)
                horizontalLineTo(16.2f)
                curveTo(14.8f, 9.75f, 13.8f, 10.8f, 13.8f, 12.1f)
                curveTo(13.8f, 12.9f, 14.2f, 13.5f, 14.7f, 14.1f)
                curveTo(15.2f, 14.7f, 15.5f, 15.4f, 15.5f, 16.3f)
                curveTo(15.5f, 18.4f, 13.8f, 20.75f, 12.0f, 20.75f)
                moveTo(8.0f, 9.5f)
                horizontalLineTo(8.02f)
                moveTo(11.5f, 7.0f)
                horizontalLineTo(11.52f)
                moveTo(15.5f, 7.5f)
                horizontalLineTo(15.52f)
                moveTo(7.5f, 13.5f)
                horizontalLineTo(7.52f)
            }
        }
    }

    val PlaybackCircle: ImageVector by lazy {
        vector("SonoraPlaybackCircle") {
            strokePath {
                moveTo(12.0f, 3.0f)
                arcTo(9.0f, 9.0f, 0f, true, true, 11.99f, 3.0f)
            }
            path(fill = Ink) {
                moveTo(10.0f, 8.6f)
                curveTo(10.0f, 7.98f, 10.68f, 7.6f, 11.2f, 7.93f)
                lineTo(16.2f, 11.13f)
                curveTo(16.68f, 11.44f, 16.68f, 12.16f, 16.2f, 12.47f)
                lineTo(11.2f, 15.67f)
                curveTo(10.68f, 16.0f, 10.0f, 15.62f, 10.0f, 15.0f)
                close()
            }
        }
    }

    val AudioSliders: ImageVector by lazy {
        vector("SonoraAudioSliders") {
            strokePath {
                moveTo(4.0f, 7.0f)
                horizontalLineTo(10.0f)
                moveTo(14.0f, 7.0f)
                horizontalLineTo(20.0f)
                moveTo(12.0f, 5.0f)
                arcTo(2.0f, 2.0f, 0f, true, true, 11.99f, 5.0f)
                moveTo(4.0f, 12.0f)
                horizontalLineTo(6.0f)
                moveTo(10.0f, 12.0f)
                horizontalLineTo(20.0f)
                moveTo(8.0f, 10.0f)
                arcTo(2.0f, 2.0f, 0f, true, true, 7.99f, 10.0f)
                moveTo(4.0f, 17.0f)
                horizontalLineTo(14.0f)
                moveTo(18.0f, 17.0f)
                horizontalLineTo(20.0f)
                moveTo(16.0f, 15.0f)
                arcTo(2.0f, 2.0f, 0f, true, true, 15.99f, 15.0f)
            }
        }
    }

    val DownloadTray: ImageVector by lazy {
        vector("SonoraDownloadTray") {
            strokePath {
                moveTo(12.0f, 4.0f)
                verticalLineTo(14.5f)
                moveTo(8.0f, 10.5f)
                lineTo(12.0f, 14.5f)
                lineTo(16.0f, 10.5f)
                moveTo(4.5f, 16.0f)
                verticalLineTo(18.0f)
                curveTo(4.5f, 19.1f, 5.4f, 20.0f, 6.5f, 20.0f)
                horizontalLineTo(17.5f)
                curveTo(18.6f, 20.0f, 19.5f, 19.1f, 19.5f, 18.0f)
                verticalLineTo(16.0f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        vector("SonoraGlobe") {
            strokePath {
                moveTo(12.0f, 3.0f)
                arcTo(9.0f, 9.0f, 0f, true, true, 11.99f, 3.0f)
                moveTo(3.5f, 12.0f)
                horizontalLineTo(20.5f)
                moveTo(12.0f, 3.0f)
                curveTo(14.5f, 5.6f, 15.75f, 8.6f, 15.75f, 12.0f)
                curveTo(15.75f, 15.4f, 14.5f, 18.4f, 12.0f, 21.0f)
                moveTo(12.0f, 3.0f)
                curveTo(9.5f, 5.6f, 8.25f, 8.6f, 8.25f, 12.0f)
                curveTo(8.25f, 15.4f, 9.5f, 18.4f, 12.0f, 21.0f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        vector("SonoraShield") {
            strokePath {
                moveTo(12.0f, 3.0f)
                lineTo(19.0f, 6.0f)
                verticalLineTo(11.5f)
                curveTo(19.0f, 16.0f, 16.0f, 19.6f, 12.0f, 21.0f)
                curveTo(8.0f, 19.6f, 5.0f, 16.0f, 5.0f, 11.5f)
                verticalLineTo(6.0f)
                close()
                moveTo(12.0f, 9.0f)
                verticalLineTo(13.0f)
            }
        }
    }

    val SyncArrows: ImageVector by lazy {
        vector("SonoraSyncArrows") {
            strokePath {
                moveTo(20.0f, 11.5f)
                arcTo(8.0f, 8.0f, 0f, false, false, 6.4f, 6.3f)
                moveTo(4.0f, 12.5f)
                arcTo(8.0f, 8.0f, 0f, false, false, 17.6f, 17.7f)
                moveTo(6.0f, 3.5f)
                verticalLineTo(6.7f)
                horizontalLineTo(9.2f)
                moveTo(18.0f, 20.5f)
                verticalLineTo(17.3f)
                horizontalLineTo(14.8f)
            }
        }
    }

    val UpdateCircle: ImageVector by lazy {
        vector("SonoraUpdateCircle") {
            strokePath {
                moveTo(12.0f, 3.0f)
                arcTo(9.0f, 9.0f, 0f, true, true, 11.99f, 3.0f)
                moveTo(12.0f, 16.0f)
                verticalLineTo(8.0f)
                moveTo(8.5f, 11.5f)
                lineTo(12.0f, 8.0f)
                lineTo(15.5f, 11.5f)
            }
        }
    }

    val InfoCircle: ImageVector by lazy {
        vector("SonoraInfoCircle") {
            strokePath {
                moveTo(12.0f, 3.0f)
                arcTo(9.0f, 9.0f, 0f, true, true, 11.99f, 3.0f)
                moveTo(12.0f, 11.0f)
                verticalLineTo(16.5f)
                moveTo(12.0f, 8.0f)
                horizontalLineTo(12.02f)
            }
        }
    }

    private inline fun vector(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()

    private inline fun ImageVector.Builder.strokePath(
        width: Float = STROKE,
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ) = path(
        stroke = Ink,
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block,
    )
}
