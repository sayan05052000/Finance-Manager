package com.samiy.financemanager.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Exact Material Rounded vector subset extracted from material-icons-core/extended 1.7.3 (saves 36.8 MB on Desktop). */
object FinMngrIcons {

    private var _backspace: ImageVector? = null
    val Backspace: ImageVector
        get() {
            _backspace?.let { return it }
            return ImageVector.Builder(
                name = "AutoMirrored.Rounded.Backspace",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = true
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(22f, 3f)
                    lineTo(7f, 3f)
                    curveToRelative(-0.69f, 0f, -1.23f, 0.35f, -1.59f, 0.88f)
                    lineTo(0.37f, 11.45f)
                    curveToRelative(-0.22f, 0.34f, -0.22f, 0.77f, 0f, 1.11f)
                    lineToRelative(5.04f, 7.56f)
                    curveToRelative(0.36f, 0.52f, 0.9f, 0.88f, 1.59f, 0.88f)
                    horizontalLineToRelative(15f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    lineTo(24f, 5f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    close()
                    moveTo(18.3f, 16.3f)
                    curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0f)
                    lineTo(14f, 13.41f)
                    lineToRelative(-2.89f, 2.89f)
                    curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0f)
                    curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0f, -1.41f)
                    lineTo(12.59f, 12f)
                    lineTo(9.7f, 9.11f)
                    curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0f, -1.41f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                    lineTo(14f, 10.59f)
                    lineToRelative(2.89f, -2.89f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                    curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0f, 1.41f)
                    lineTo(15.41f, 12f)
                    lineToRelative(2.89f, 2.89f)
                    curveToRelative(0.38f, 0.38f, 0.38f, 1.02f, 0f, 1.41f)
                    close()
                }
            }.build().also { _backspace = it }
        }

    private var _menuBook: ImageVector? = null
    val MenuBook: ImageVector
        get() {
            _menuBook?.let { return it }
            return ImageVector.Builder(
                name = "AutoMirrored.Rounded.MenuBook",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = true
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(17.5f, 4.5f)
                    curveToRelative(-1.95f, 0f, -4.05f, 0.4f, -5.5f, 1.5f)
                    curveToRelative(-1.45f, -1.1f, -3.55f, -1.5f, -5.5f, -1.5f)
                    curveToRelative(-1.45f, 0f, -2.99f, 0.22f, -4.28f, 0.79f)
                    curveTo(1.49f, 5.62f, 1f, 6.33f, 1f, 7.14f)
                    lineToRelative(0f, 11.28f)
                    curveToRelative(0f, 1.3f, 1.22f, 2.26f, 2.48f, 1.94f)
                    curveTo(4.46f, 20.11f, 5.5f, 20f, 6.5f, 20f)
                    curveToRelative(1.56f, 0f, 3.22f, 0.26f, 4.56f, 0.92f)
                    curveToRelative(0.6f, 0.3f, 1.28f, 0.3f, 1.87f, 0f)
                    curveToRelative(1.34f, -0.67f, 3f, -0.92f, 4.56f, -0.92f)
                    curveToRelative(1f, 0f, 2.04f, 0.11f, 3.02f, 0.36f)
                    curveToRelative(1.26f, 0.33f, 2.48f, -0.63f, 2.48f, -1.94f)
                    lineToRelative(0f, -11.28f)
                    curveToRelative(0f, -0.81f, -0.49f, -1.52f, -1.22f, -1.85f)
                    curveTo(20.49f, 4.72f, 18.95f, 4.5f, 17.5f, 4.5f)
                    close()
                    moveTo(21f, 17.23f)
                    curveToRelative(0f, 0.63f, -0.58f, 1.09f, -1.2f, 0.98f)
                    curveToRelative(-0.75f, -0.14f, -1.53f, -0.2f, -2.3f, -0.2f)
                    curveToRelative(-1.7f, 0f, -4.15f, 0.65f, -5.5f, 1.5f)
                    verticalLineTo(8f)
                    curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                    curveToRelative(0.92f, 0f, 1.83f, 0.09f, 2.7f, 0.28f)
                    curveToRelative(0.46f, 0.1f, 0.8f, 0.51f, 0.8f, 0.98f)
                    verticalLineTo(17.23f)
                    close()
                }
                path(fill = SolidColor(Color.Black)) {
                    moveTo(13.98f, 11.01f)
                    curveToRelative(-0.32f, 0f, -0.61f, -0.2f, -0.71f, -0.52f)
                    curveToRelative(-0.13f, -0.39f, 0.09f, -0.82f, 0.48f, -0.94f)
                    curveToRelative(1.54f, -0.5f, 3.53f, -0.66f, 5.36f, -0.45f)
                    curveToRelative(0.41f, 0.05f, 0.71f, 0.42f, 0.66f, 0.83f)
                    curveToRelative(-0.05f, 0.41f, -0.42f, 0.71f, -0.83f, 0.66f)
                    curveToRelative(-1.62f, -0.19f, -3.39f, -0.04f, -4.73f, 0.39f)
                    curveTo(14.13f, 10.99f, 14.05f, 11.01f, 13.98f, 11.01f)
                    close()
                }
                path(fill = SolidColor(Color.Black)) {
                    moveTo(13.98f, 13.67f)
                    curveToRelative(-0.32f, 0f, -0.61f, -0.2f, -0.71f, -0.52f)
                    curveToRelative(-0.13f, -0.39f, 0.09f, -0.82f, 0.48f, -0.94f)
                    curveToRelative(1.53f, -0.5f, 3.53f, -0.66f, 5.36f, -0.45f)
                    curveToRelative(0.41f, 0.05f, 0.71f, 0.42f, 0.66f, 0.83f)
                    curveToRelative(-0.05f, 0.41f, -0.42f, 0.71f, -0.83f, 0.66f)
                    curveToRelative(-1.62f, -0.19f, -3.39f, -0.04f, -4.73f, 0.39f)
                    curveTo(14.13f, 13.66f, 14.05f, 13.67f, 13.98f, 13.67f)
                    close()
                }
                path(fill = SolidColor(Color.Black)) {
                    moveTo(13.98f, 16.33f)
                    curveToRelative(-0.32f, 0f, -0.61f, -0.2f, -0.71f, -0.52f)
                    curveToRelative(-0.13f, -0.39f, 0.09f, -0.82f, 0.48f, -0.94f)
                    curveToRelative(1.53f, -0.5f, 3.53f, -0.66f, 5.36f, -0.45f)
                    curveToRelative(0.41f, 0.05f, 0.71f, 0.42f, 0.66f, 0.83f)
                    curveToRelative(-0.05f, 0.41f, -0.42f, 0.7f, -0.83f, 0.66f)
                    curveToRelative(-1.62f, -0.19f, -3.39f, -0.04f, -4.73f, 0.39f)
                    curveTo(14.13f, 16.32f, 14.05f, 16.33f, 13.98f, 16.33f)
                    close()
                }
            }.build().also { _menuBook = it }
        }

    private var _receiptLong: ImageVector? = null
    val ReceiptLong: ImageVector
        get() {
            _receiptLong?.let { return it }
            return ImageVector.Builder(
                name = "AutoMirrored.Rounded.ReceiptLong",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = true
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(14f, 9f)
                    horizontalLineToRelative(-4f)
                    curveTo(9.45f, 9f, 9f, 8.55f, 9f, 8f)
                    verticalLineToRelative(0f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    horizontalLineToRelative(4f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    verticalLineToRelative(0f)
                    curveTo(15f, 8.55f, 14.55f, 9f, 14f, 9f)
                    close()
                }
                path(fill = SolidColor(Color.Black)) {
                    moveTo(14f, 12f)
                    horizontalLineToRelative(-4f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    verticalLineToRelative(0f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    horizontalLineToRelative(4f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    verticalLineToRelative(0f)
                    curveTo(15f, 11.55f, 14.55f, 12f, 14f, 12f)
                    close()
                }
                path(fill = SolidColor(Color.Black)) {
                    moveTo(19.5f, 3.5f)
                    lineTo(18f, 2f)
                    lineToRelative(-1.5f, 1.5f)
                    lineTo(15f, 2f)
                    lineToRelative(-1.5f, 1.5f)
                    lineTo(12f, 2f)
                    lineToRelative(-1.5f, 1.5f)
                    lineTo(9f, 2f)
                    lineTo(7.5f, 3.5f)
                    lineTo(6f, 2f)
                    verticalLineToRelative(14f)
                    horizontalLineTo(4f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(2f)
                    curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f)
                    horizontalLineToRelative(12f)
                    curveToRelative(1.66f, 0f, 3f, -1.34f, 3f, -3f)
                    verticalLineTo(2f)
                    lineTo(19.5f, 3.5f)
                    close()
                    moveTo(15f, 20f)
                    horizontalLineTo(6f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    verticalLineToRelative(-1f)
                    horizontalLineToRelative(3f)
                    horizontalLineToRelative(4f)
                    horizontalLineToRelative(3f)
                    verticalLineTo(20f)
                    close()
                    moveTo(19f, 19f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f)
                    reflectiveCurveToRelative(-1f, -0.45f, -1f, -1f)
                    verticalLineToRelative(-2f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineToRelative(-2f)
                    horizontalLineToRelative(-2f)
                    horizontalLineTo(8f)
                    verticalLineTo(5f)
                    horizontalLineToRelative(11f)
                    verticalLineTo(19f)
                    close()
                }
                path(fill = SolidColor(Color.Black)) {
                    moveTo(17f, 8f)
                    moveToRelative(-1f, 0f)
                    arcToRelative(1f, 1f, 0f, true, true, 2f, 0f)
                    arcToRelative(1f, 1f, 0f, true, true, -2f, 0f)
                }
                path(fill = SolidColor(Color.Black)) {
                    moveTo(17f, 11f)
                    moveToRelative(-1f, 0f)
                    arcToRelative(1f, 1f, 0f, true, true, 2f, 0f)
                    arcToRelative(1f, 1f, 0f, true, true, -2f, 0f)
                }
            }.build().also { _receiptLong = it }
        }

    private var _send: ImageVector? = null
    val Send: ImageVector
        get() {
            _send?.let { return it }
            return ImageVector.Builder(
                name = "AutoMirrored.Rounded.Send",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = true
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(3.4f, 20.4f)
                    lineToRelative(17.45f, -7.48f)
                    curveToRelative(0.81f, -0.35f, 0.81f, -1.49f, 0f, -1.84f)
                    lineTo(3.4f, 3.6f)
                    curveToRelative(-0.66f, -0.29f, -1.39f, 0.2f, -1.39f, 0.91f)
                    lineTo(2f, 9.12f)
                    curveToRelative(0f, 0.5f, 0.37f, 0.93f, 0.87f, 0.99f)
                    lineTo(17f, 12f)
                    lineTo(2.87f, 13.88f)
                    curveToRelative(-0.5f, 0.07f, -0.87f, 0.5f, -0.87f, 1f)
                    lineToRelative(0.01f, 4.61f)
                    curveToRelative(0f, 0.71f, 0.73f, 1.2f, 1.39f, 0.91f)
                    close()
                }
            }.build().also { _send = it }
        }

    private var _showChart: ImageVector? = null
    val ShowChart: ImageVector
        get() {
            _showChart?.let { return it }
            return ImageVector.Builder(
                name = "AutoMirrored.Rounded.ShowChart",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = true
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(4.2f, 17.78f)
                    lineToRelative(5.3f, -5.3f)
                    lineToRelative(3.25f, 3.25f)
                    curveToRelative(0.41f, 0.41f, 1.07f, 0.39f, 1.45f, -0.04f)
                    lineToRelative(7.17f, -8.07f)
                    curveToRelative(0.35f, -0.39f, 0.33f, -0.99f, -0.04f, -1.37f)
                    curveToRelative(-0.4f, -0.4f, -1.07f, -0.39f, -1.45f, 0.04f)
                    lineToRelative(-6.39f, 7.18f)
                    lineToRelative(-3.29f, -3.29f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineToRelative(-6.09f, 6.1f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineToRelative(0.09f, 0.09f)
                    curveToRelative(0.39f, 0.39f, 1.03f, 0.39f, 1.41f, 0f)
                    close()
                }
            }.build().also { _showChart = it }
        }

    private var _trendingUp: ImageVector? = null
    val TrendingUp: ImageVector
        get() {
            _trendingUp?.let { return it }
            return ImageVector.Builder(
                name = "AutoMirrored.Rounded.TrendingUp",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = true
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(16.85f, 6.85f)
                    lineToRelative(1.44f, 1.44f)
                    lineToRelative(-4.88f, 4.88f)
                    lineToRelative(-3.29f, -3.29f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineToRelative(-6f, 6.01f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineTo(9.41f, 12f)
                    lineToRelative(3.29f, 3.29f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineToRelative(5.59f, -5.58f)
                    lineToRelative(1.44f, 1.44f)
                    curveToRelative(0.31f, 0.31f, 0.85f, 0.09f, 0.85f, -0.35f)
                    verticalLineTo(6.5f)
                    curveToRelative(0.01f, -0.28f, -0.21f, -0.5f, -0.49f, -0.5f)
                    horizontalLineToRelative(-4.29f)
                    curveToRelative(-0.45f, 0f, -0.67f, 0.54f, -0.36f, 0.85f)
                    close()
                }
            }.build().also { _trendingUp = it }
        }

    private var _accountBalance: ImageVector? = null
    val AccountBalance: ImageVector
        get() {
            _accountBalance?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.AccountBalance",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(4f, 11.5f)
                    verticalLineToRelative(4f)
                    curveToRelative(0f, 0.83f, 0.67f, 1.5f, 1.5f, 1.5f)
                    reflectiveCurveTo(7f, 16.33f, 7f, 15.5f)
                    verticalLineToRelative(-4f)
                    curveToRelative(0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
                    reflectiveCurveTo(4f, 10.67f, 4f, 11.5f)
                    close()
                    moveTo(10f, 11.5f)
                    verticalLineToRelative(4f)
                    curveToRelative(0f, 0.83f, 0.67f, 1.5f, 1.5f, 1.5f)
                    reflectiveCurveToRelative(1.5f, -0.67f, 1.5f, -1.5f)
                    verticalLineToRelative(-4f)
                    curveToRelative(0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
                    reflectiveCurveToRelative(-1.5f, 0.67f, -1.5f, 1.5f)
                    close()
                    moveTo(3.5f, 22f)
                    horizontalLineToRelative(16f)
                    curveToRelative(0.83f, 0f, 1.5f, -0.67f, 1.5f, -1.5f)
                    reflectiveCurveToRelative(-0.67f, -1.5f, -1.5f, -1.5f)
                    horizontalLineToRelative(-16f)
                    curveToRelative(-0.83f, 0f, -1.5f, 0.67f, -1.5f, 1.5f)
                    reflectiveCurveTo(2.67f, 22f, 3.5f, 22f)
                    close()
                    moveTo(16f, 11.5f)
                    verticalLineToRelative(4f)
                    curveToRelative(0f, 0.83f, 0.67f, 1.5f, 1.5f, 1.5f)
                    reflectiveCurveToRelative(1.5f, -0.67f, 1.5f, -1.5f)
                    verticalLineToRelative(-4f)
                    curveToRelative(0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
                    reflectiveCurveToRelative(-1.5f, 0.67f, -1.5f, 1.5f)
                    close()
                    moveTo(10.57f, 1.49f)
                    lineToRelative(-7.9f, 4.16f)
                    curveToRelative(-0.41f, 0.21f, -0.67f, 0.64f, -0.67f, 1.1f)
                    curveTo(2f, 7.44f, 2.56f, 8f, 3.25f, 8f)
                    horizontalLineToRelative(16.51f)
                    curveTo(20.44f, 8f, 21f, 7.44f, 21f, 6.75f)
                    curveToRelative(0f, -0.46f, -0.26f, -0.89f, -0.67f, -1.1f)
                    lineToRelative(-7.9f, -4.16f)
                    curveToRelative(-0.58f, -0.31f, -1.28f, -0.31f, -1.86f, 0f)
                    close()
                }
            }.build().also { _accountBalance = it }
        }

    private var _accountCircle: ImageVector? = null
    val AccountCircle: ImageVector
        get() {
            _accountCircle?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.AccountCircle",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 2f)
                    curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                    reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
                    reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
                    reflectiveCurveTo(17.52f, 2f, 12f, 2f)
                    close()
                    moveTo(12f, 6f)
                    curveToRelative(1.93f, 0f, 3.5f, 1.57f, 3.5f, 3.5f)
                    reflectiveCurveTo(13.93f, 13f, 12f, 13f)
                    reflectiveCurveToRelative(-3.5f, -1.57f, -3.5f, -3.5f)
                    reflectiveCurveTo(10.07f, 6f, 12f, 6f)
                    close()
                    moveTo(12f, 20f)
                    curveToRelative(-2.03f, 0f, -4.43f, -0.82f, -6.14f, -2.88f)
                    curveTo(7.55f, 15.8f, 9.68f, 15f, 12f, 15f)
                    reflectiveCurveToRelative(4.45f, 0.8f, 6.14f, 2.12f)
                    curveTo(16.43f, 19.18f, 14.03f, 20f, 12f, 20f)
                    close()
                }
            }.build().also { _accountCircle = it }
        }

    private var _add: ImageVector? = null
    val Add: ImageVector
        get() {
            _add?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Add",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(18f, 13f)
                    horizontalLineToRelative(-5f)
                    verticalLineToRelative(5f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f)
                    reflectiveCurveToRelative(-1f, -0.45f, -1f, -1f)
                    verticalLineToRelative(-5f)
                    horizontalLineTo(6f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    reflectiveCurveToRelative(0.45f, -1f, 1f, -1f)
                    horizontalLineToRelative(5f)
                    verticalLineTo(6f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                    verticalLineToRelative(5f)
                    horizontalLineToRelative(5f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    close()
                }
            }.build().also { _add = it }
        }

    private var _arrowDownward: ImageVector? = null
    val ArrowDownward: ImageVector
        get() {
            _arrowDownward?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.ArrowDownward",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(11f, 5f)
                    verticalLineToRelative(11.17f)
                    lineToRelative(-4.88f, -4.88f)
                    curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.42f, 0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineToRelative(6.59f, 6.59f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineToRelative(6.59f, -6.59f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineTo(13f, 16.17f)
                    verticalLineTo(5f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    close()
                }
            }.build().also { _arrowDownward = it }
        }

    private var _arrowDropDown: ImageVector? = null
    val ArrowDropDown: ImageVector
        get() {
            _arrowDropDown?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.ArrowDropDown",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(8.71f, 11.71f)
                    lineToRelative(2.59f, 2.59f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineToRelative(2.59f, -2.59f)
                    curveToRelative(0.63f, -0.63f, 0.18f, -1.71f, -0.71f, -1.71f)
                    horizontalLineTo(9.41f)
                    curveToRelative(-0.89f, 0f, -1.33f, 1.08f, -0.7f, 1.71f)
                    close()
                }
            }.build().also { _arrowDropDown = it }
        }

    private var _arrowUpward: ImageVector? = null
    val ArrowUpward: ImageVector
        get() {
            _arrowUpward?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.ArrowUpward",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(13f, 19f)
                    verticalLineTo(7.83f)
                    lineToRelative(4.88f, 4.88f)
                    curveToRelative(0.39f, 0.39f, 1.03f, 0.39f, 1.42f, 0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    lineToRelative(-6.59f, -6.59f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineToRelative(-6.6f, 6.58f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineTo(11f, 7.83f)
                    verticalLineTo(19f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                    close()
                }
            }.build().also { _arrowUpward = it }
        }

    private var _autoAwesome: ImageVector? = null
    val AutoAwesome: ImageVector
        get() {
            _autoAwesome?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.AutoAwesome",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(19.46f, 8f)
                    lineToRelative(0.79f, -1.75f)
                    lineTo(22f, 5.46f)
                    curveToRelative(0.39f, -0.18f, 0.39f, -0.73f, 0f, -0.91f)
                    lineToRelative(-1.75f, -0.79f)
                    lineTo(19.46f, 2f)
                    curveToRelative(-0.18f, -0.39f, -0.73f, -0.39f, -0.91f, 0f)
                    lineToRelative(-0.79f, 1.75f)
                    lineTo(16f, 4.54f)
                    curveToRelative(-0.39f, 0.18f, -0.39f, 0.73f, 0f, 0.91f)
                    lineToRelative(1.75f, 0.79f)
                    lineTo(18.54f, 8f)
                    curveTo(18.72f, 8.39f, 19.28f, 8.39f, 19.46f, 8f)
                    close()
                    moveTo(11.5f, 9.5f)
                    lineTo(9.91f, 6f)
                    curveTo(9.56f, 5.22f, 8.44f, 5.22f, 8.09f, 6f)
                    lineTo(6.5f, 9.5f)
                    lineTo(3f, 11.09f)
                    curveToRelative(-0.78f, 0.36f, -0.78f, 1.47f, 0f, 1.82f)
                    lineToRelative(3.5f, 1.59f)
                    lineTo(8.09f, 18f)
                    curveToRelative(0.36f, 0.78f, 1.47f, 0.78f, 1.82f, 0f)
                    lineToRelative(1.59f, -3.5f)
                    lineToRelative(3.5f, -1.59f)
                    curveToRelative(0.78f, -0.36f, 0.78f, -1.47f, 0f, -1.82f)
                    lineTo(11.5f, 9.5f)
                    close()
                    moveTo(18.54f, 16f)
                    lineToRelative(-0.79f, 1.75f)
                    lineTo(16f, 18.54f)
                    curveToRelative(-0.39f, 0.18f, -0.39f, 0.73f, 0f, 0.91f)
                    lineToRelative(1.75f, 0.79f)
                    lineTo(18.54f, 22f)
                    curveToRelative(0.18f, 0.39f, 0.73f, 0.39f, 0.91f, 0f)
                    lineToRelative(0.79f, -1.75f)
                    lineTo(22f, 19.46f)
                    curveToRelative(0.39f, -0.18f, 0.39f, -0.73f, 0f, -0.91f)
                    lineToRelative(-1.75f, -0.79f)
                    lineTo(19.46f, 16f)
                    curveTo(19.28f, 15.61f, 18.72f, 15.61f, 18.54f, 16f)
                    close()
                }
            }.build().also { _autoAwesome = it }
        }

    private var _brightness6: ImageVector? = null
    val Brightness6: ImageVector
        get() {
            _brightness6?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Brightness6",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(20f, 15.31f)
                    lineToRelative(2.6f, -2.6f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    lineTo(20f, 8.69f)
                    lineTo(20f, 5f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineToRelative(-3.69f)
                    lineToRelative(-2.6f, -2.6f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineTo(8.69f, 4f)
                    lineTo(5f, 4f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(3.69f)
                    lineToRelative(-2.6f, 2.6f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineTo(4f, 15.3f)
                    lineTo(4f, 19f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(3.69f)
                    lineToRelative(2.6f, 2.6f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineToRelative(2.6f, -2.6f)
                    lineTo(19f, 20f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-3.69f)
                    close()
                    moveTo(12f, 16.9f)
                    lineTo(12f, 7.1f)
                    curveToRelative(0f, -0.61f, 0.55f, -1.11f, 1.15f, -0.99f)
                    curveTo(15.91f, 6.65f, 18f, 9.08f, 18f, 12f)
                    reflectiveCurveToRelative(-2.09f, 5.35f, -4.85f, 5.89f)
                    curveToRelative(-0.6f, 0.12f, -1.15f, -0.38f, -1.15f, -0.99f)
                    close()
                }
            }.build().also { _brightness6 = it }
        }

    private var _calculate: ImageVector? = null
    val Calculate: ImageVector
        get() {
            _calculate?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Calculate",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(19f, 3f)
                    horizontalLineTo(5f)
                    curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                    verticalLineToRelative(14f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(14f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    verticalLineTo(5f)
                    curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                    close()
                    moveTo(13.56f, 6.53f)
                    lineTo(13.56f, 6.53f)
                    curveToRelative(0.29f, -0.29f, 0.77f, -0.29f, 1.06f, 0f)
                    lineToRelative(0.88f, 0.88f)
                    lineToRelative(0.88f, -0.88f)
                    curveToRelative(0.29f, -0.29f, 0.77f, -0.29f, 1.06f, 0f)
                    lineToRelative(0f, 0f)
                    curveToRelative(0.29f, 0.29f, 0.29f, 0.77f, 0f, 1.06f)
                    lineToRelative(-0.88f, 0.88f)
                    lineToRelative(0.88f, 0.88f)
                    curveToRelative(0.29f, 0.29f, 0.29f, 0.77f, 0f, 1.06f)
                    verticalLineToRelative(0f)
                    curveToRelative(-0.29f, 0.29f, -0.77f, 0.29f, -1.06f, 0f)
                    lineTo(15.5f, 9.54f)
                    lineToRelative(-0.88f, 0.88f)
                    curveToRelative(-0.29f, 0.29f, -0.77f, 0.29f, -1.06f, 0f)
                    lineToRelative(0f, 0f)
                    curveToRelative(-0.29f, -0.29f, -0.29f, -0.77f, 0f, -1.06f)
                    lineToRelative(0.88f, -0.88f)
                    lineToRelative(-0.88f, -0.88f)
                    curveTo(13.26f, 7.3f, 13.26f, 6.82f, 13.56f, 6.53f)
                    close()
                    moveTo(7f, 7.72f)
                    horizontalLineToRelative(3.5f)
                    curveToRelative(0.41f, 0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(0f)
                    curveToRelative(0f, 0.41f, -0.34f, 0.75f, -0.75f, 0.75f)
                    horizontalLineTo(7f)
                    curveToRelative(-0.41f, 0f, -0.75f, -0.34f, -0.75f, -0.75f)
                    verticalLineToRelative(0f)
                    curveTo(6.25f, 8.06f, 6.59f, 7.72f, 7f, 7.72f)
                    close()
                    moveTo(10.75f, 16f)
                    horizontalLineTo(9.5f)
                    verticalLineToRelative(1.25f)
                    curveTo(9.5f, 17.66f, 9.16f, 18f, 8.75f, 18f)
                    horizontalLineToRelative(0f)
                    curveTo(8.34f, 18f, 8f, 17.66f, 8f, 17.25f)
                    verticalLineTo(16f)
                    horizontalLineTo(6.75f)
                    curveTo(6.34f, 16f, 6f, 15.66f, 6f, 15.25f)
                    verticalLineToRelative(0f)
                    curveToRelative(0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    horizontalLineTo(8f)
                    verticalLineToRelative(-1.25f)
                    curveToRelative(0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    horizontalLineToRelative(0f)
                    curveToRelative(0.41f, 0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(1.25f)
                    horizontalLineToRelative(1.25f)
                    curveToRelative(0.41f, 0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(0f)
                    curveTo(11.5f, 15.66f, 11.16f, 16f, 10.75f, 16f)
                    close()
                    moveTo(17.25f, 17.25f)
                    horizontalLineToRelative(-3.5f)
                    curveToRelative(-0.41f, 0f, -0.75f, -0.34f, -0.75f, -0.75f)
                    lineToRelative(0f, 0f)
                    curveToRelative(0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    horizontalLineToRelative(3.5f)
                    curveToRelative(0.41f, 0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    lineToRelative(0f, 0f)
                    curveTo(18f, 16.91f, 17.66f, 17.25f, 17.25f, 17.25f)
                    close()
                    moveTo(17.25f, 14.75f)
                    horizontalLineToRelative(-3.5f)
                    curveTo(13.34f, 14.75f, 13f, 14.41f, 13f, 14f)
                    verticalLineToRelative(0f)
                    curveToRelative(0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    horizontalLineToRelative(3.5f)
                    curveToRelative(0.41f, 0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(0f)
                    curveTo(18f, 14.41f, 17.66f, 14.75f, 17.25f, 14.75f)
                    close()
                }
            }.build().also { _calculate = it }
        }

    private var _calendarMonth: ImageVector? = null
    val CalendarMonth: ImageVector
        get() {
            _calendarMonth?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.CalendarMonth",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(17f, 2f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(1f)
                    horizontalLineTo(8f)
                    verticalLineTo(3f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveTo(6f, 2.45f, 6f, 3f)
                    verticalLineToRelative(1f)
                    horizontalLineTo(5f)
                    curveTo(3.89f, 4f, 3.01f, 4.9f, 3.01f, 6f)
                    lineTo(3f, 20f)
                    curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f)
                    horizontalLineToRelative(14f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    verticalLineTo(6f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    horizontalLineToRelative(-1f)
                    verticalLineTo(3f)
                    curveTo(18f, 2.45f, 17.55f, 2f, 17f, 2f)
                    close()
                    moveTo(19f, 20f)
                    horizontalLineTo(5f)
                    verticalLineTo(10f)
                    horizontalLineToRelative(14f)
                    verticalLineTo(20f)
                    close()
                    moveTo(11f, 13f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    reflectiveCurveTo(11f, 13.55f, 11f, 13f)
                    close()
                    moveTo(7f, 13f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    reflectiveCurveTo(7f, 13.55f, 7f, 13f)
                    close()
                    moveTo(15f, 13f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    reflectiveCurveTo(15f, 13.55f, 15f, 13f)
                    close()
                    moveTo(11f, 17f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    reflectiveCurveTo(11f, 17.55f, 11f, 17f)
                    close()
                    moveTo(7f, 17f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    reflectiveCurveTo(7f, 17.55f, 7f, 17f)
                    close()
                    moveTo(15f, 17f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    reflectiveCurveTo(15f, 17.55f, 15f, 17f)
                    close()
                }
            }.build().also { _calendarMonth = it }
        }

    private var _category: ImageVector? = null
    val Category: ImageVector
        get() {
            _category?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Category",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(11.15f, 3.4f)
                    lineTo(7.43f, 9.48f)
                    curveToRelative(-0.41f, 0.66f, 0.07f, 1.52f, 0.85f, 1.52f)
                    horizontalLineToRelative(7.43f)
                    curveToRelative(0.78f, 0f, 1.26f, -0.86f, 0.85f, -1.52f)
                    lineTo(12.85f, 3.4f)
                    curveToRelative(-0.39f, -0.64f, -1.31f, -0.64f, -1.7f, 0f)
                    close()
                }
                path(fill = SolidColor(Color.Black)) {
                    moveTo(17.5f, 17.5f)
                    moveToRelative(-4.5f, 0f)
                    arcToRelative(4.5f, 4.5f, 0f, true, true, 9f, 0f)
                    arcToRelative(4.5f, 4.5f, 0f, true, true, -9f, 0f)
                }
                path(fill = SolidColor(Color.Black)) {
                    moveTo(4f, 21.5f)
                    horizontalLineToRelative(6f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-6f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineTo(4f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(6f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    close()
                }
            }.build().also { _category = it }
        }

    private var _checkCircle: ImageVector? = null
    val CheckCircle: ImageVector
        get() {
            _checkCircle?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.CheckCircle",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 2f)
                    curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                    reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
                    reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
                    reflectiveCurveTo(17.52f, 2f, 12f, 2f)
                    close()
                    moveTo(9.29f, 16.29f)
                    lineTo(5.7f, 12.7f)
                    curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0f, -1.41f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                    lineTo(10f, 14.17f)
                    lineToRelative(6.88f, -6.88f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                    curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0f, 1.41f)
                    lineToRelative(-7.59f, 7.59f)
                    curveToRelative(-0.38f, 0.39f, -1.02f, 0.39f, -1.41f, 0f)
                    close()
                }
            }.build().also { _checkCircle = it }
        }

    private var _close: ImageVector? = null
    val Close: ImageVector
        get() {
            _close?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Close",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(18.3f, 5.71f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineTo(12f, 10.59f)
                    lineTo(7.11f, 5.7f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineTo(10.59f, 12f)
                    lineTo(5.7f, 16.89f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineTo(12f, 13.41f)
                    lineToRelative(4.89f, 4.89f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    lineTo(13.41f, 12f)
                    lineToRelative(4.89f, -4.89f)
                    curveToRelative(0.38f, -0.38f, 0.38f, -1.02f, 0f, -1.4f)
                    close()
                }
            }.build().also { _close = it }
        }

    private var _cloudSync: ImageVector? = null
    val CloudSync: ImageVector
        get() {
            _cloudSync?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.CloudSync",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(24f, 17.48f)
                    curveToRelative(0f, 1.38f, -1.12f, 2.5f, -2.5f, 2.5f)
                    lineTo(15f, 20f)
                    curveToRelative(-1.66f, 0f, -3f, -1.34f, -3f, -3f)
                    curveToRelative(0f, -1.6f, 1.26f, -2.9f, 2.84f, -2.98f)
                    curveTo(15.4f, 12.83f, 16.6f, 12f, 18f, 12f)
                    curveToRelative(1.76f, 0f, 3.2f, 1.3f, 3.45f, 2.99f)
                    curveToRelative(0.02f, 0f, 0.03f, -0.01f, 0.05f, -0.01f)
                    curveTo(22.88f, 14.98f, 24f, 16.1f, 24f, 17.48f)
                    close()
                    moveTo(10f, 15f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(1.44f)
                    curveToRelative(-1.22f, -1.1f, -2f, -2.67f, -2f, -4.44f)
                    curveToRelative(0f, -2.38f, 1.39f, -4.43f, 3.4f, -5.4f)
                    curveTo(9.77f, 6.42f, 10f, 6.04f, 10f, 5.63f)
                    curveToRelative(0f, -0.71f, -0.73f, -1.18f, -1.37f, -0.88f)
                    curveTo(5.89f, 6.03f, 4f, 8.79f, 4f, 12f)
                    curveToRelative(0f, 2.4f, 1.06f, 4.54f, 2.73f, 6f)
                    horizontalLineTo(5f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(4f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineTo(15f)
                    close()
                    moveTo(19f, 6f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    horizontalLineToRelative(-4f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(4f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                    verticalLineTo(7.56f)
                    curveToRelative(0.98f, 0.89f, 1.68f, 2.08f, 1.92f, 3.44f)
                    lineToRelative(2.02f, 0f)
                    curveToRelative(-0.25f, -1.99f, -1.23f, -3.74f, -2.66f, -5f)
                    horizontalLineTo(19f)
                    close()
                }
            }.build().also { _cloudSync = it }
        }

    private var _creditCard: ImageVector? = null
    val CreditCard: ImageVector
        get() {
            _creditCard?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.CreditCard",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(20f, 4f)
                    lineTo(4f, 4f)
                    curveToRelative(-1.11f, 0f, -1.99f, 0.89f, -1.99f, 2f)
                    lineTo(2f, 18f)
                    curveToRelative(0f, 1.11f, 0.89f, 2f, 2f, 2f)
                    horizontalLineToRelative(16f)
                    curveToRelative(1.11f, 0f, 2f, -0.89f, 2f, -2f)
                    lineTo(22f, 6f)
                    curveToRelative(0f, -1.11f, -0.89f, -2f, -2f, -2f)
                    close()
                    moveTo(19f, 18f)
                    lineTo(5f, 18f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    verticalLineToRelative(-5f)
                    horizontalLineToRelative(16f)
                    verticalLineToRelative(5f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f)
                    close()
                    moveTo(20f, 8f)
                    lineTo(4f, 8f)
                    lineTo(4f, 6f)
                    horizontalLineToRelative(16f)
                    verticalLineToRelative(2f)
                    close()
                }
            }.build().also { _creditCard = it }
        }

    private var _dashboard: ImageVector? = null
    val Dashboard: ImageVector
        get() {
            _dashboard?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Dashboard",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(4f, 13f)
                    horizontalLineToRelative(6f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    lineTo(11f, 4f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    lineTo(4f, 3f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(8f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    close()
                    moveTo(4f, 21f)
                    horizontalLineToRelative(6f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-4f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    lineTo(4f, 15f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(4f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    close()
                    moveTo(14f, 21f)
                    horizontalLineToRelative(6f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-8f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineToRelative(-6f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(8f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    close()
                    moveTo(13f, 4f)
                    verticalLineToRelative(4f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(6f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    lineTo(21f, 4f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineToRelative(-6f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    close()
                }
            }.build().also { _dashboard = it }
        }

    private var _deleteOutline: ImageVector? = null
    val DeleteOutline: ImageVector
        get() {
            _deleteOutline?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.DeleteOutline",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(6f, 19f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(8f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    lineTo(18f, 9f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    lineTo(8f, 7f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(10f)
                    close()
                    moveTo(9f, 9f)
                    horizontalLineToRelative(6f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    verticalLineToRelative(8f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f)
                    lineTo(9f, 19f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    verticalLineToRelative(-8f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    close()
                    moveTo(15.5f, 4f)
                    lineToRelative(-0.71f, -0.71f)
                    curveToRelative(-0.18f, -0.18f, -0.44f, -0.29f, -0.7f, -0.29f)
                    lineTo(9.91f, 3f)
                    curveToRelative(-0.26f, 0f, -0.52f, 0.11f, -0.7f, 0.29f)
                    lineTo(8.5f, 4f)
                    lineTo(6f, 4f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(12f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    horizontalLineToRelative(-2.5f)
                    close()
                }
            }.build().also { _deleteOutline = it }
        }

    private var _deleteSweep: ImageVector? = null
    val DeleteSweep: ImageVector
        get() {
            _deleteSweep?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.DeleteSweep",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(16f, 16f)
                    horizontalLineToRelative(2f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    horizontalLineToRelative(-2f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    reflectiveCurveToRelative(0.45f, -1f, 1f, -1f)
                    close()
                    moveTo(16f, 8f)
                    horizontalLineToRelative(5f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    horizontalLineToRelative(-5f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    reflectiveCurveToRelative(0.45f, -1f, 1f, -1f)
                    close()
                    moveTo(16f, 12f)
                    horizontalLineToRelative(4f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    horizontalLineToRelative(-4f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    reflectiveCurveToRelative(0.45f, -1f, 1f, -1f)
                    close()
                    moveTo(3f, 18f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(6f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    lineTo(13f, 8f)
                    lineTo(3f, 8f)
                    verticalLineToRelative(10f)
                    close()
                    moveTo(13f, 5f)
                    horizontalLineToRelative(-2f)
                    lineToRelative(-0.71f, -0.71f)
                    curveToRelative(-0.18f, -0.18f, -0.44f, -0.29f, -0.7f, -0.29f)
                    lineTo(6.41f, 4f)
                    curveToRelative(-0.26f, 0f, -0.52f, 0.11f, -0.7f, 0.29f)
                    lineTo(5f, 5f)
                    lineTo(3f, 5f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(10f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    close()
                }
            }.build().also { _deleteSweep = it }
        }

    private var _devices: ImageVector? = null
    val Devices: ImageVector
        get() {
            _devices?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Devices",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(4f, 7f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    horizontalLineToRelative(16f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    lineTo(4f, 4f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(11f)
                    horizontalLineToRelative(-0.5f)
                    curveToRelative(-0.83f, 0f, -1.5f, 0.67f, -1.5f, 1.5f)
                    reflectiveCurveTo(0.67f, 20f, 1.5f, 20f)
                    lineTo(14f, 20f)
                    verticalLineToRelative(-3f)
                    lineTo(4f, 17f)
                    lineTo(4f, 7f)
                    close()
                    moveTo(23f, 8f)
                    horizontalLineToRelative(-6f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(10f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(6f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    lineTo(24f, 9f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    close()
                    moveTo(22f, 17f)
                    horizontalLineToRelative(-4f)
                    verticalLineToRelative(-7f)
                    horizontalLineToRelative(4f)
                    verticalLineToRelative(7f)
                    close()
                }
            }.build().also { _devices = it }
        }

    private var _download: ImageVector? = null
    val Download: ImageVector
        get() {
            _download?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Download",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(16.59f, 9f)
                    horizontalLineTo(15f)
                    verticalLineTo(4f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineToRelative(-4f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(5f)
                    horizontalLineTo(7.41f)
                    curveToRelative(-0.89f, 0f, -1.34f, 1.08f, -0.71f, 1.71f)
                    lineToRelative(4.59f, 4.59f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineToRelative(4.59f, -4.59f)
                    curveToRelative(0.63f, -0.63f, 0.19f, -1.71f, -0.7f, -1.71f)
                    close()
                    moveTo(5f, 19f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(12f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    horizontalLineTo(6f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    close()
                }
            }.build().also { _download = it }
        }

    private var _edit: ImageVector? = null
    val Edit: ImageVector
        get() {
            _edit?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Edit",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(3f, 17.46f)
                    verticalLineToRelative(3.04f)
                    curveToRelative(0f, 0.28f, 0.22f, 0.5f, 0.5f, 0.5f)
                    horizontalLineToRelative(3.04f)
                    curveToRelative(0.13f, 0f, 0.26f, -0.05f, 0.35f, -0.15f)
                    lineTo(17.81f, 9.94f)
                    lineToRelative(-3.75f, -3.75f)
                    lineTo(3.15f, 17.1f)
                    curveToRelative(-0.1f, 0.1f, -0.15f, 0.22f, -0.15f, 0.36f)
                    close()
                    moveTo(20.71f, 7.04f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    lineToRelative(-2.34f, -2.34f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineToRelative(-1.83f, 1.83f)
                    lineToRelative(3.75f, 3.75f)
                    lineToRelative(1.83f, -1.83f)
                    close()
                }
            }.build().also { _edit = it }
        }

    private var _errorOutline: ImageVector? = null
    val ErrorOutline: ImageVector
        get() {
            _errorOutline?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.ErrorOutline",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 7f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    verticalLineToRelative(4f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f)
                    reflectiveCurveToRelative(-1f, -0.45f, -1f, -1f)
                    lineTo(11f, 8f)
                    curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                    close()
                    moveTo(11.99f, 2f)
                    curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
                    reflectiveCurveToRelative(4.47f, 10f, 9.99f, 10f)
                    curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                    reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
                    close()
                    moveTo(12f, 20f)
                    curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f)
                    reflectiveCurveToRelative(3.58f, -8f, 8f, -8f)
                    reflectiveCurveToRelative(8f, 3.58f, 8f, 8f)
                    reflectiveCurveToRelative(-3.58f, 8f, -8f, 8f)
                    close()
                    moveTo(13f, 17f)
                    horizontalLineToRelative(-2f)
                    verticalLineToRelative(-2f)
                    horizontalLineToRelative(2f)
                    verticalLineToRelative(2f)
                    close()
                }
            }.build().also { _errorOutline = it }
        }

    private var _eventAvailable: ImageVector? = null
    val EventAvailable: ImageVector
        get() {
            _eventAvailable?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.EventAvailable",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(16f, 10.53f)
                    curveToRelative(-0.29f, -0.29f, -0.77f, -0.29f, -1.06f, 0f)
                    lineToRelative(-4.35f, 4.35f)
                    lineTo(9f, 13.29f)
                    curveToRelative(-0.29f, -0.29f, -0.77f, -0.29f, -1.06f, 0f)
                    curveToRelative(-0.29f, 0.29f, -0.29f, 0.77f, 0f, 1.06f)
                    lineToRelative(1.94f, 1.94f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineToRelative(4.7f, -4.7f)
                    curveToRelative(0.3f, -0.29f, 0.3f, -0.77f, 0.01f, -1.06f)
                    close()
                    moveTo(19f, 3f)
                    horizontalLineToRelative(-1f)
                    lineTo(18f, 2f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(1f)
                    lineTo(8f, 3f)
                    lineTo(8f, 2f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(1f)
                    lineTo(5f, 3f)
                    curveToRelative(-1.11f, 0f, -1.99f, 0.9f, -1.99f, 2f)
                    lineTo(3f, 19f)
                    curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f)
                    horizontalLineToRelative(14f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    lineTo(21f, 5f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    close()
                    moveTo(18f, 19f)
                    lineTo(6f, 19f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    lineTo(5f, 8f)
                    horizontalLineToRelative(14f)
                    verticalLineToRelative(10f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f)
                    close()
                }
            }.build().also { _eventAvailable = it }
        }

    private var _explore: ImageVector? = null
    val Explore: ImageVector
        get() {
            _explore?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Explore",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 10.9f)
                    curveToRelative(-0.61f, 0f, -1.1f, 0.49f, -1.1f, 1.1f)
                    reflectiveCurveToRelative(0.49f, 1.1f, 1.1f, 1.1f)
                    curveToRelative(0.61f, 0f, 1.1f, -0.49f, 1.1f, -1.1f)
                    reflectiveCurveToRelative(-0.49f, -1.1f, -1.1f, -1.1f)
                    close()
                    moveTo(12f, 2f)
                    curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                    reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
                    reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
                    reflectiveCurveTo(17.52f, 2f, 12f, 2f)
                    close()
                    moveTo(14.19f, 14.19f)
                    lineTo(6f, 18f)
                    lineToRelative(3.81f, -8.19f)
                    lineTo(18f, 6f)
                    lineToRelative(-3.81f, 8.19f)
                    close()
                }
            }.build().also { _explore = it }
        }

    private var _filterList: ImageVector? = null
    val FilterList: ImageVector
        get() {
            _filterList?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.FilterList",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(11f, 18f)
                    horizontalLineToRelative(2f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    horizontalLineToRelative(-2f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    close()
                    moveTo(3f, 7f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(16f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    lineTo(4f, 6f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    close()
                    moveTo(7f, 13f)
                    horizontalLineToRelative(10f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    lineTo(7f, 11f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    close()
                }
            }.build().also { _filterList = it }
        }

    private var _fingerprint: ImageVector? = null
    val Fingerprint: ImageVector
        get() {
            _fingerprint?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Fingerprint",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(17.81f, 4.47f)
                    curveToRelative(-0.08f, 0f, -0.16f, -0.02f, -0.23f, -0.06f)
                    curveTo(15.66f, 3.42f, 14f, 3f, 12.01f, 3f)
                    curveToRelative(-1.98f, 0f, -3.86f, 0.47f, -5.57f, 1.41f)
                    curveToRelative(-0.24f, 0.13f, -0.54f, 0.04f, -0.68f, -0.2f)
                    curveToRelative(-0.13f, -0.24f, -0.04f, -0.55f, 0.2f, -0.68f)
                    curveTo(7.82f, 2.52f, 9.86f, 2f, 12.01f, 2f)
                    curveToRelative(2.13f, 0f, 3.99f, 0.47f, 6.03f, 1.52f)
                    curveToRelative(0.25f, 0.13f, 0.34f, 0.43f, 0.21f, 0.67f)
                    curveToRelative(-0.09f, 0.18f, -0.26f, 0.28f, -0.44f, 0.28f)
                    close()
                    moveTo(3.5f, 9.72f)
                    curveToRelative(-0.1f, 0f, -0.2f, -0.03f, -0.29f, -0.09f)
                    curveToRelative(-0.23f, -0.16f, -0.28f, -0.47f, -0.12f, -0.7f)
                    curveToRelative(0.99f, -1.4f, 2.25f, -2.5f, 3.75f, -3.27f)
                    curveTo(9.98f, 4.04f, 14f, 4.03f, 17.15f, 5.65f)
                    curveToRelative(1.5f, 0.77f, 2.76f, 1.86f, 3.75f, 3.25f)
                    curveToRelative(0.16f, 0.22f, 0.11f, 0.54f, -0.12f, 0.7f)
                    curveToRelative(-0.23f, 0.16f, -0.54f, 0.11f, -0.7f, -0.12f)
                    curveToRelative(-0.9f, -1.26f, -2.04f, -2.25f, -3.39f, -2.94f)
                    curveToRelative(-2.87f, -1.47f, -6.54f, -1.47f, -9.4f, 0.01f)
                    curveToRelative(-1.36f, 0.7f, -2.5f, 1.7f, -3.4f, 2.96f)
                    curveToRelative(-0.08f, 0.14f, -0.23f, 0.21f, -0.39f, 0.21f)
                    close()
                    moveTo(9.75f, 21.79f)
                    curveToRelative(-0.13f, 0f, -0.26f, -0.05f, -0.35f, -0.15f)
                    curveToRelative(-0.87f, -0.87f, -1.34f, -1.43f, -2.01f, -2.64f)
                    curveToRelative(-0.69f, -1.23f, -1.05f, -2.73f, -1.05f, -4.34f)
                    curveToRelative(0f, -2.97f, 2.54f, -5.39f, 5.66f, -5.39f)
                    reflectiveCurveToRelative(5.66f, 2.42f, 5.66f, 5.39f)
                    curveToRelative(0f, 0.28f, -0.22f, 0.5f, -0.5f, 0.5f)
                    reflectiveCurveToRelative(-0.5f, -0.22f, -0.5f, -0.5f)
                    curveToRelative(0f, -2.42f, -2.09f, -4.39f, -4.66f, -4.39f)
                    reflectiveCurveToRelative(-4.66f, 1.97f, -4.66f, 4.39f)
                    curveToRelative(0f, 1.44f, 0.32f, 2.77f, 0.93f, 3.85f)
                    curveToRelative(0.64f, 1.15f, 1.08f, 1.64f, 1.85f, 2.42f)
                    curveToRelative(0.19f, 0.2f, 0.19f, 0.51f, 0f, 0.71f)
                    curveToRelative(-0.11f, 0.1f, -0.24f, 0.15f, -0.37f, 0.15f)
                    close()
                    moveTo(16.92f, 19.94f)
                    curveToRelative(-1.19f, 0f, -2.24f, -0.3f, -3.1f, -0.89f)
                    curveToRelative(-1.49f, -1.01f, -2.38f, -2.65f, -2.38f, -4.39f)
                    curveToRelative(0f, -0.28f, 0.22f, -0.5f, 0.5f, -0.5f)
                    reflectiveCurveToRelative(0.5f, 0.22f, 0.5f, 0.5f)
                    curveToRelative(0f, 1.41f, 0.72f, 2.74f, 1.94f, 3.56f)
                    curveToRelative(0.71f, 0.48f, 1.54f, 0.71f, 2.54f, 0.71f)
                    curveToRelative(0.24f, 0f, 0.64f, -0.03f, 1.04f, -0.1f)
                    curveToRelative(0.27f, -0.05f, 0.53f, 0.13f, 0.58f, 0.41f)
                    curveToRelative(0.05f, 0.27f, -0.13f, 0.53f, -0.41f, 0.58f)
                    curveToRelative(-0.57f, 0.11f, -1.07f, 0.12f, -1.21f, 0.12f)
                    close()
                    moveTo(14.91f, 22f)
                    curveToRelative(-0.04f, 0f, -0.09f, -0.01f, -0.13f, -0.02f)
                    curveToRelative(-1.59f, -0.44f, -2.63f, -1.03f, -3.72f, -2.1f)
                    curveToRelative(-1.4f, -1.39f, -2.17f, -3.24f, -2.17f, -5.22f)
                    curveToRelative(0f, -1.62f, 1.38f, -2.94f, 3.08f, -2.94f)
                    reflectiveCurveToRelative(3.08f, 1.32f, 3.08f, 2.94f)
                    curveToRelative(0f, 1.07f, 0.93f, 1.94f, 2.08f, 1.94f)
                    reflectiveCurveToRelative(2.08f, -0.87f, 2.08f, -1.94f)
                    curveToRelative(0f, -3.77f, -3.25f, -6.83f, -7.25f, -6.83f)
                    curveToRelative(-2.84f, 0f, -5.44f, 1.58f, -6.61f, 4.03f)
                    curveToRelative(-0.39f, 0.81f, -0.59f, 1.76f, -0.59f, 2.8f)
                    curveToRelative(0f, 0.78f, 0.07f, 2.01f, 0.67f, 3.61f)
                    curveToRelative(0.1f, 0.26f, -0.03f, 0.55f, -0.29f, 0.64f)
                    curveToRelative(-0.26f, 0.1f, -0.55f, -0.04f, -0.64f, -0.29f)
                    curveToRelative(-0.49f, -1.31f, -0.73f, -2.61f, -0.73f, -3.96f)
                    curveToRelative(0f, -1.2f, 0.23f, -2.29f, 0.68f, -3.24f)
                    curveToRelative(1.33f, -2.79f, 4.28f, -4.6f, 7.51f, -4.6f)
                    curveToRelative(4.55f, 0f, 8.25f, 3.51f, 8.25f, 7.83f)
                    curveToRelative(0f, 1.62f, -1.38f, 2.94f, -3.08f, 2.94f)
                    reflectiveCurveToRelative(-3.08f, -1.32f, -3.08f, -2.94f)
                    curveToRelative(0f, -1.07f, -0.93f, -1.94f, -2.08f, -1.94f)
                    reflectiveCurveToRelative(-2.08f, 0.87f, -2.08f, 1.94f)
                    curveToRelative(0f, 1.71f, 0.66f, 3.31f, 1.87f, 4.51f)
                    curveToRelative(0.95f, 0.94f, 1.86f, 1.46f, 3.27f, 1.85f)
                    curveToRelative(0.27f, 0.07f, 0.42f, 0.35f, 0.35f, 0.61f)
                    curveToRelative(-0.05f, 0.23f, -0.26f, 0.38f, -0.47f, 0.38f)
                    close()
                }
            }.build().also { _fingerprint = it }
        }

    private var _flag: ImageVector? = null
    val Flag: ImageVector
        get() {
            _flag?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Flag",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(14.4f, 6f)
                    lineToRelative(-0.24f, -1.2f)
                    curveToRelative(-0.09f, -0.46f, -0.5f, -0.8f, -0.98f, -0.8f)
                    horizontalLineTo(6f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(15f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-6f)
                    horizontalLineToRelative(5.6f)
                    lineToRelative(0.24f, 1.2f)
                    curveToRelative(0.09f, 0.47f, 0.5f, 0.8f, 0.98f, 0.8f)
                    horizontalLineTo(19f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineTo(7f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineToRelative(-4.6f)
                    close()
                }
            }.build().also { _flag = it }
        }

    private var _history: ImageVector? = null
    val History: ImageVector
        get() {
            _history?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.History",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(13.26f, 3f)
                    curveTo(8.17f, 2.86f, 4f, 6.95f, 4f, 12f)
                    lineTo(2.21f, 12f)
                    curveToRelative(-0.45f, 0f, -0.67f, 0.54f, -0.35f, 0.85f)
                    lineToRelative(2.79f, 2.8f)
                    curveToRelative(0.2f, 0.2f, 0.51f, 0.2f, 0.71f, 0f)
                    lineToRelative(2.79f, -2.8f)
                    curveToRelative(0.31f, -0.31f, 0.09f, -0.85f, -0.36f, -0.85f)
                    lineTo(6f, 12f)
                    curveToRelative(0f, -3.9f, 3.18f, -7.05f, 7.1f, -7f)
                    curveToRelative(3.72f, 0.05f, 6.85f, 3.18f, 6.9f, 6.9f)
                    curveToRelative(0.05f, 3.91f, -3.1f, 7.1f, -7f, 7.1f)
                    curveToRelative(-1.61f, 0f, -3.1f, -0.55f, -4.28f, -1.48f)
                    curveToRelative(-0.4f, -0.31f, -0.96f, -0.28f, -1.32f, 0.08f)
                    curveToRelative(-0.42f, 0.42f, -0.39f, 1.13f, 0.08f, 1.49f)
                    curveTo(9f, 20.29f, 10.91f, 21f, 13f, 21f)
                    curveToRelative(5.05f, 0f, 9.14f, -4.17f, 9f, -9.26f)
                    curveToRelative(-0.13f, -4.69f, -4.05f, -8.61f, -8.74f, -8.74f)
                    close()
                    moveTo(12.75f, 8f)
                    curveToRelative(-0.41f, 0f, -0.75f, 0.34f, -0.75f, 0.75f)
                    verticalLineToRelative(3.68f)
                    curveToRelative(0f, 0.35f, 0.19f, 0.68f, 0.49f, 0.86f)
                    lineToRelative(3.12f, 1.85f)
                    curveToRelative(0.36f, 0.21f, 0.82f, 0.09f, 1.03f, -0.26f)
                    curveToRelative(0.21f, -0.36f, 0.09f, -0.82f, -0.26f, -1.03f)
                    lineToRelative(-2.88f, -1.71f)
                    verticalLineToRelative(-3.4f)
                    curveToRelative(0f, -0.4f, -0.34f, -0.74f, -0.75f, -0.74f)
                    close()
                }
            }.build().also { _history = it }
        }

    private var _lightbulb: ImageVector? = null
    val Lightbulb: ImageVector
        get() {
            _lightbulb?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Lightbulb",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 22f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    horizontalLineToRelative(-4f)
                    curveTo(10f, 21.1f, 10.9f, 22f, 12f, 22f)
                    close()
                }
                path(fill = SolidColor(Color.Black)) {
                    moveTo(9f, 19f)
                    horizontalLineToRelative(6f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineTo(9f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(0f)
                    curveTo(8f, 18.55f, 8.45f, 19f, 9f, 19f)
                    close()
                }
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 2f)
                    curveTo(7.86f, 2f, 4.5f, 5.36f, 4.5f, 9.5f)
                    curveToRelative(0f, 3.82f, 2.66f, 5.86f, 3.77f, 6.5f)
                    horizontalLineToRelative(7.46f)
                    curveToRelative(1.11f, -0.64f, 3.77f, -2.68f, 3.77f, -6.5f)
                    curveTo(19.5f, 5.36f, 16.14f, 2f, 12f, 2f)
                    close()
                }
            }.build().also { _lightbulb = it }
        }

    private var _lock: ImageVector? = null
    val Lock: ImageVector
        get() {
            _lock?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Lock",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(18f, 8f)
                    horizontalLineToRelative(-1f)
                    lineTo(17f, 6f)
                    curveToRelative(0f, -2.76f, -2.24f, -5f, -5f, -5f)
                    reflectiveCurveTo(7f, 3.24f, 7f, 6f)
                    verticalLineToRelative(2f)
                    lineTo(6f, 8f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(10f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(12f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    lineTo(20f, 10f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    close()
                    moveTo(12f, 17f)
                    curveToRelative(-1.1f, 0f, -2f, -0.9f, -2f, -2f)
                    reflectiveCurveToRelative(0.9f, -2f, 2f, -2f)
                    reflectiveCurveToRelative(2f, 0.9f, 2f, 2f)
                    reflectiveCurveToRelative(-0.9f, 2f, -2f, 2f)
                    close()
                    moveTo(9f, 8f)
                    lineTo(9f, 6f)
                    curveToRelative(0f, -1.66f, 1.34f, -3f, 3f, -3f)
                    reflectiveCurveToRelative(3f, 1.34f, 3f, 3f)
                    verticalLineToRelative(2f)
                    lineTo(9f, 8f)
                    close()
                }
            }.build().also { _lock = it }
        }

    private var _moreVert: ImageVector? = null
    val MoreVert: ImageVector
        get() {
            _moreVert?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.MoreVert",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 8f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f)
                    reflectiveCurveToRelative(-2f, 0.9f, -2f, 2f)
                    reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
                    close()
                    moveTo(12f, 10f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
                    reflectiveCurveToRelative(2f, -0.9f, 2f, -2f)
                    reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f)
                    close()
                    moveTo(12f, 16f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
                    reflectiveCurveToRelative(2f, -0.9f, 2f, -2f)
                    reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f)
                    close()
                }
            }.build().also { _moreVert = it }
        }

    private var _palette: ImageVector? = null
    val Palette: ImageVector
        get() {
            _palette?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Palette",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 2f)
                    curveTo(6.49f, 2f, 2f, 6.49f, 2f, 12f)
                    reflectiveCurveToRelative(4.49f, 10f, 10f, 10f)
                    curveToRelative(1.38f, 0f, 2.5f, -1.12f, 2.5f, -2.5f)
                    curveToRelative(0f, -0.61f, -0.23f, -1.2f, -0.64f, -1.67f)
                    curveToRelative(-0.08f, -0.1f, -0.13f, -0.21f, -0.13f, -0.33f)
                    curveToRelative(0f, -0.28f, 0.22f, -0.5f, 0.5f, -0.5f)
                    horizontalLineTo(16f)
                    curveToRelative(3.31f, 0f, 6f, -2.69f, 6f, -6f)
                    curveTo(22f, 6.04f, 17.51f, 2f, 12f, 2f)
                    close()
                    moveTo(17.5f, 13f)
                    curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f)
                    curveToRelative(0f, -0.83f, 0.67f, -1.5f, 1.5f, -1.5f)
                    reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                    curveTo(19f, 12.33f, 18.33f, 13f, 17.5f, 13f)
                    close()
                    moveTo(14.5f, 9f)
                    curveTo(13.67f, 9f, 13f, 8.33f, 13f, 7.5f)
                    curveTo(13f, 6.67f, 13.67f, 6f, 14.5f, 6f)
                    reflectiveCurveTo(16f, 6.67f, 16f, 7.5f)
                    curveTo(16f, 8.33f, 15.33f, 9f, 14.5f, 9f)
                    close()
                    moveTo(5f, 11.5f)
                    curveTo(5f, 10.67f, 5.67f, 10f, 6.5f, 10f)
                    reflectiveCurveTo(8f, 10.67f, 8f, 11.5f)
                    curveTo(8f, 12.33f, 7.33f, 13f, 6.5f, 13f)
                    reflectiveCurveTo(5f, 12.33f, 5f, 11.5f)
                    close()
                    moveTo(11f, 7.5f)
                    curveTo(11f, 8.33f, 10.33f, 9f, 9.5f, 9f)
                    reflectiveCurveTo(8f, 8.33f, 8f, 7.5f)
                    curveTo(8f, 6.67f, 8.67f, 6f, 9.5f, 6f)
                    reflectiveCurveTo(11f, 6.67f, 11f, 7.5f)
                    close()
                }
            }.build().also { _palette = it }
        }

    private var _playArrow: ImageVector? = null
    val PlayArrow: ImageVector
        get() {
            _playArrow?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.PlayArrow",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(8f, 6.82f)
                    verticalLineToRelative(10.36f)
                    curveToRelative(0f, 0.79f, 0.87f, 1.27f, 1.54f, 0.84f)
                    lineToRelative(8.14f, -5.18f)
                    curveToRelative(0.62f, -0.39f, 0.62f, -1.29f, 0f, -1.69f)
                    lineTo(9.54f, 5.98f)
                    curveTo(8.87f, 5.55f, 8f, 6.03f, 8f, 6.82f)
                    close()
                }
            }.build().also { _playArrow = it }
        }

    private var _refresh: ImageVector? = null
    val Refresh: ImageVector
        get() {
            _refresh?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Refresh",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(17.65f, 6.35f)
                    curveToRelative(-1.63f, -1.63f, -3.94f, -2.57f, -6.48f, -2.31f)
                    curveToRelative(-3.67f, 0.37f, -6.69f, 3.35f, -7.1f, 7.02f)
                    curveTo(3.52f, 15.91f, 7.27f, 20f, 12f, 20f)
                    curveToRelative(3.19f, 0f, 5.93f, -1.87f, 7.21f, -4.56f)
                    curveToRelative(0.32f, -0.67f, -0.16f, -1.44f, -0.9f, -1.44f)
                    curveToRelative(-0.37f, 0f, -0.72f, 0.2f, -0.88f, 0.53f)
                    curveToRelative(-1.13f, 2.43f, -3.84f, 3.97f, -6.8f, 3.31f)
                    curveToRelative(-2.22f, -0.49f, -4.01f, -2.3f, -4.48f, -4.52f)
                    curveTo(5.31f, 9.44f, 8.26f, 6f, 12f, 6f)
                    curveToRelative(1.66f, 0f, 3.14f, 0.69f, 4.22f, 1.78f)
                    lineToRelative(-1.51f, 1.51f)
                    curveToRelative(-0.63f, 0.63f, -0.19f, 1.71f, 0.7f, 1.71f)
                    horizontalLineTo(19f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineTo(6.41f)
                    curveToRelative(0f, -0.89f, -1.08f, -1.34f, -1.71f, -0.71f)
                    lineToRelative(-0.64f, 0.65f)
                    close()
                }
            }.build().also { _refresh = it }
        }

    private var _repeat: ImageVector? = null
    val Repeat: ImageVector
        get() {
            _repeat?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Repeat",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(7f, 7f)
                    horizontalLineToRelative(10f)
                    verticalLineToRelative(1.79f)
                    curveToRelative(0f, 0.45f, 0.54f, 0.67f, 0.85f, 0.35f)
                    lineToRelative(2.79f, -2.79f)
                    curveToRelative(0.2f, -0.2f, 0.2f, -0.51f, 0f, -0.71f)
                    lineToRelative(-2.79f, -2.79f)
                    curveToRelative(-0.31f, -0.31f, -0.85f, -0.09f, -0.85f, 0.36f)
                    lineTo(17f, 5f)
                    lineTo(6f, 5f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(4f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                    lineTo(7f, 7f)
                    close()
                    moveTo(17f, 17f)
                    lineTo(7f, 17f)
                    verticalLineToRelative(-1.79f)
                    curveToRelative(0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
                    lineToRelative(-2.79f, 2.79f)
                    curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0f, 0.71f)
                    lineToRelative(2.79f, 2.79f)
                    curveToRelative(0.31f, 0.31f, 0.85f, 0.09f, 0.85f, -0.36f)
                    lineTo(7f, 19f)
                    horizontalLineToRelative(11f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-4f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(3f)
                    close()
                }
            }.build().also { _repeat = it }
        }

    private var _schedule: ImageVector? = null
    val Schedule: ImageVector
        get() {
            _schedule?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Schedule",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(11.99f, 2f)
                    curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
                    reflectiveCurveToRelative(4.47f, 10f, 9.99f, 10f)
                    curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                    reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
                    close()
                    moveTo(12f, 20f)
                    curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f)
                    reflectiveCurveToRelative(3.58f, -8f, 8f, -8f)
                    reflectiveCurveToRelative(8f, 3.58f, 8f, 8f)
                    reflectiveCurveToRelative(-3.58f, 8f, -8f, 8f)
                    close()
                    moveTo(11.78f, 7f)
                    horizontalLineToRelative(-0.06f)
                    curveToRelative(-0.4f, 0f, -0.72f, 0.32f, -0.72f, 0.72f)
                    verticalLineToRelative(4.72f)
                    curveToRelative(0f, 0.35f, 0.18f, 0.68f, 0.49f, 0.86f)
                    lineToRelative(4.15f, 2.49f)
                    curveToRelative(0.34f, 0.2f, 0.78f, 0.1f, 0.98f, -0.24f)
                    curveToRelative(0.21f, -0.34f, 0.1f, -0.79f, -0.25f, -0.99f)
                    lineToRelative(-3.87f, -2.3f)
                    lineTo(12.5f, 7.72f)
                    curveToRelative(0f, -0.4f, -0.32f, -0.72f, -0.72f, -0.72f)
                    close()
                }
            }.build().also { _schedule = it }
        }

    private var _search: ImageVector? = null
    val Search: ImageVector
        get() {
            _search?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Search",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(15.5f, 14f)
                    horizontalLineToRelative(-0.79f)
                    lineToRelative(-0.28f, -0.27f)
                    curveToRelative(1.2f, -1.4f, 1.82f, -3.31f, 1.48f, -5.34f)
                    curveToRelative(-0.47f, -2.78f, -2.79f, -5f, -5.59f, -5.34f)
                    curveToRelative(-4.23f, -0.52f, -7.79f, 3.04f, -7.27f, 7.27f)
                    curveToRelative(0.34f, 2.8f, 2.56f, 5.12f, 5.34f, 5.59f)
                    curveToRelative(2.03f, 0.34f, 3.94f, -0.28f, 5.34f, -1.48f)
                    lineToRelative(0.27f, 0.28f)
                    verticalLineToRelative(0.79f)
                    lineToRelative(4.25f, 4.25f)
                    curveToRelative(0.41f, 0.41f, 1.08f, 0.41f, 1.49f, 0f)
                    curveToRelative(0.41f, -0.41f, 0.41f, -1.08f, 0f, -1.49f)
                    lineTo(15.5f, 14f)
                    close()
                    moveTo(9.5f, 14f)
                    curveTo(7.01f, 14f, 5f, 11.99f, 5f, 9.5f)
                    reflectiveCurveTo(7.01f, 5f, 9.5f, 5f)
                    reflectiveCurveTo(14f, 7.01f, 14f, 9.5f)
                    reflectiveCurveTo(11.99f, 14f, 9.5f, 14f)
                    close()
                }
            }.build().also { _search = it }
        }

    private var _shield: ImageVector? = null
    val Shield: ImageVector
        get() {
            _shield?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Shield",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(11.3f, 2.26f)
                    lineToRelative(-6f, 2.25f)
                    curveTo(4.52f, 4.81f, 4f, 5.55f, 4f, 6.39f)
                    verticalLineToRelative(4.7f)
                    curveToRelative(0f, 4.83f, 3.13f, 9.37f, 7.43f, 10.75f)
                    curveToRelative(0.37f, 0.12f, 0.77f, 0.12f, 1.14f, 0f)
                    curveToRelative(4.3f, -1.38f, 7.43f, -5.91f, 7.43f, -10.75f)
                    verticalLineToRelative(-4.7f)
                    curveToRelative(0f, -0.83f, -0.52f, -1.58f, -1.3f, -1.87f)
                    lineToRelative(-6f, -2.25f)
                    curveTo(12.25f, 2.09f, 11.75f, 2.09f, 11.3f, 2.26f)
                    close()
                }
            }.build().also { _shield = it }
        }

    private var _swapHoriz: ImageVector? = null
    val SwapHoriz: ImageVector
        get() {
            _swapHoriz?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.SwapHoriz",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(6.14f, 11.86f)
                    lineToRelative(-2.78f, 2.79f)
                    curveToRelative(-0.19f, 0.2f, -0.19f, 0.51f, 0f, 0.71f)
                    lineToRelative(2.78f, 2.79f)
                    curveToRelative(0.31f, 0.32f, 0.85f, 0.09f, 0.85f, -0.35f)
                    lineTo(6.99f, 16f)
                    lineTo(13f, 16f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                    lineTo(6.99f, 14f)
                    verticalLineToRelative(-1.79f)
                    curveToRelative(0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
                    close()
                    moveTo(20.65f, 8.65f)
                    lineToRelative(-2.78f, -2.79f)
                    curveToRelative(-0.31f, -0.32f, -0.85f, -0.09f, -0.85f, 0.35f)
                    lineTo(17.02f, 8f)
                    lineTo(11f, 8f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(6.01f)
                    verticalLineToRelative(1.79f)
                    curveToRelative(0f, 0.45f, 0.54f, 0.67f, 0.85f, 0.35f)
                    lineToRelative(2.78f, -2.79f)
                    curveToRelative(0.2f, -0.19f, 0.2f, -0.51f, 0.01f, -0.7f)
                    close()
                }
            }.build().also { _swapHoriz = it }
        }

    private var _swapVert: ImageVector? = null
    val SwapVert: ImageVector
        get() {
            _swapVert?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.SwapVert",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(16f, 17.01f)
                    verticalLineTo(11f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(6.01f)
                    horizontalLineToRelative(-1.79f)
                    curveToRelative(-0.45f, 0f, -0.67f, 0.54f, -0.35f, 0.85f)
                    lineToRelative(2.79f, 2.78f)
                    curveToRelative(0.2f, 0.19f, 0.51f, 0.19f, 0.71f, 0f)
                    lineToRelative(2.79f, -2.78f)
                    curveToRelative(0.32f, -0.31f, 0.09f, -0.85f, -0.35f, -0.85f)
                    horizontalLineTo(16f)
                    close()
                    moveTo(8.65f, 3.35f)
                    lineTo(5.86f, 6.14f)
                    curveToRelative(-0.32f, 0.31f, -0.1f, 0.85f, 0.35f, 0.85f)
                    horizontalLineTo(8f)
                    verticalLineTo(13f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                    verticalLineTo(6.99f)
                    horizontalLineToRelative(1.79f)
                    curveToRelative(0.45f, 0f, 0.67f, -0.54f, 0.35f, -0.85f)
                    lineTo(9.35f, 3.35f)
                    curveToRelative(-0.19f, -0.19f, -0.51f, -0.19f, -0.7f, 0f)
                    close()
                }
            }.build().also { _swapVert = it }
        }

    private var _sync: ImageVector? = null
    val Sync: ImageVector
        get() {
            _sync?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Sync",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 4f)
                    lineTo(12f, 2.21f)
                    curveToRelative(0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
                    lineToRelative(-2.8f, 2.79f)
                    curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0f, 0.71f)
                    lineToRelative(2.79f, 2.79f)
                    curveToRelative(0.32f, 0.31f, 0.86f, 0.09f, 0.86f, -0.36f)
                    lineTo(12f, 6f)
                    curveToRelative(3.31f, 0f, 6f, 2.69f, 6f, 6f)
                    curveToRelative(0f, 0.79f, -0.15f, 1.56f, -0.44f, 2.25f)
                    curveToRelative(-0.15f, 0.36f, -0.04f, 0.77f, 0.23f, 1.04f)
                    curveToRelative(0.51f, 0.51f, 1.37f, 0.33f, 1.64f, -0.34f)
                    curveToRelative(0.37f, -0.91f, 0.57f, -1.91f, 0.57f, -2.95f)
                    curveToRelative(0f, -4.42f, -3.58f, -8f, -8f, -8f)
                    close()
                    moveTo(12f, 18f)
                    curveToRelative(-3.31f, 0f, -6f, -2.69f, -6f, -6f)
                    curveToRelative(0f, -0.79f, 0.15f, -1.56f, 0.44f, -2.25f)
                    curveToRelative(0.15f, -0.36f, 0.04f, -0.77f, -0.23f, -1.04f)
                    curveToRelative(-0.51f, -0.51f, -1.37f, -0.33f, -1.64f, 0.34f)
                    curveTo(4.2f, 9.96f, 4f, 10.96f, 4f, 12f)
                    curveToRelative(0f, 4.42f, 3.58f, 8f, 8f, 8f)
                    verticalLineToRelative(1.79f)
                    curveToRelative(0f, 0.45f, 0.54f, 0.67f, 0.85f, 0.35f)
                    lineToRelative(2.79f, -2.79f)
                    curveToRelative(0.2f, -0.2f, 0.2f, -0.51f, 0f, -0.71f)
                    lineToRelative(-2.79f, -2.79f)
                    curveToRelative(-0.31f, -0.31f, -0.85f, -0.09f, -0.85f, 0.36f)
                    lineTo(12f, 18f)
                    close()
                }
            }.build().also { _sync = it }
        }

    private var _systemUpdate: ImageVector? = null
    val SystemUpdate: ImageVector
        get() {
            _systemUpdate?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.SystemUpdate",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(17f, 1.01f)
                    lineTo(7f, 1f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(18f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(10f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    lineTo(19f, 3f)
                    curveToRelative(0f, -1.1f, -0.9f, -1.99f, -2f, -1.99f)
                    close()
                    moveTo(17f, 19f)
                    lineTo(7f, 19f)
                    lineTo(7f, 5f)
                    horizontalLineToRelative(10f)
                    verticalLineToRelative(14f)
                    close()
                    moveTo(14.79f, 13f)
                    lineTo(13f, 13f)
                    lineTo(13f, 9f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    reflectiveCurveToRelative(-1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(4f)
                    lineTo(9.21f, 13f)
                    curveToRelative(-0.45f, 0f, -0.67f, 0.54f, -0.35f, 0.85f)
                    lineToRelative(2.79f, 2.79f)
                    curveToRelative(0.2f, 0.2f, 0.51f, 0.2f, 0.71f, 0f)
                    lineToRelative(2.79f, -2.79f)
                    curveToRelative(0.31f, -0.31f, 0.09f, -0.85f, -0.36f, -0.85f)
                    close()
                }
            }.build().also { _systemUpdate = it }
        }

    private var _visibility: ImageVector? = null
    val Visibility: ImageVector
        get() {
            _visibility?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.Visibility",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 4f)
                    curveTo(7f, 4f, 2.73f, 7.11f, 1f, 11.5f)
                    curveTo(2.73f, 15.89f, 7f, 19f, 12f, 19f)
                    reflectiveCurveToRelative(9.27f, -3.11f, 11f, -7.5f)
                    curveTo(21.27f, 7.11f, 17f, 4f, 12f, 4f)
                    close()
                    moveTo(12f, 16.5f)
                    curveToRelative(-2.76f, 0f, -5f, -2.24f, -5f, -5f)
                    reflectiveCurveToRelative(2.24f, -5f, 5f, -5f)
                    reflectiveCurveToRelative(5f, 2.24f, 5f, 5f)
                    reflectiveCurveToRelative(-2.24f, 5f, -5f, 5f)
                    close()
                    moveTo(12f, 8.5f)
                    curveToRelative(-1.66f, 0f, -3f, 1.34f, -3f, 3f)
                    reflectiveCurveToRelative(1.34f, 3f, 3f, 3f)
                    reflectiveCurveToRelative(3f, -1.34f, 3f, -3f)
                    reflectiveCurveToRelative(-1.34f, -3f, -3f, -3f)
                    close()
                }
            }.build().also { _visibility = it }
        }

    private var _visibilityOff: ImageVector? = null
    val VisibilityOff: ImageVector
        get() {
            _visibilityOff?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.VisibilityOff",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 6.5f)
                    curveToRelative(2.76f, 0f, 5f, 2.24f, 5f, 5f)
                    curveToRelative(0f, 0.51f, -0.1f, 1f, -0.24f, 1.46f)
                    lineToRelative(3.06f, 3.06f)
                    curveToRelative(1.39f, -1.23f, 2.49f, -2.77f, 3.18f, -4.53f)
                    curveTo(21.27f, 7.11f, 17f, 4f, 12f, 4f)
                    curveToRelative(-1.27f, 0f, -2.49f, 0.2f, -3.64f, 0.57f)
                    lineToRelative(2.17f, 2.17f)
                    curveToRelative(0.47f, -0.14f, 0.96f, -0.24f, 1.47f, -0.24f)
                    close()
                    moveTo(2.71f, 3.16f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineToRelative(1.97f, 1.97f)
                    curveTo(3.06f, 7.83f, 1.77f, 9.53f, 1f, 11.5f)
                    curveTo(2.73f, 15.89f, 7f, 19f, 12f, 19f)
                    curveToRelative(1.52f, 0f, 2.97f, -0.3f, 4.31f, -0.82f)
                    lineToRelative(2.72f, 2.72f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    lineTo(4.13f, 3.16f)
                    curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.42f, 0f)
                    close()
                    moveTo(12f, 16.5f)
                    curveToRelative(-2.76f, 0f, -5f, -2.24f, -5f, -5f)
                    curveToRelative(0f, -0.77f, 0.18f, -1.5f, 0.49f, -2.14f)
                    lineToRelative(1.57f, 1.57f)
                    curveToRelative(-0.03f, 0.18f, -0.06f, 0.37f, -0.06f, 0.57f)
                    curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f)
                    curveToRelative(0.2f, 0f, 0.38f, -0.03f, 0.57f, -0.07f)
                    lineTo(14.14f, 16f)
                    curveToRelative(-0.65f, 0.32f, -1.37f, 0.5f, -2.14f, 0.5f)
                    close()
                    moveTo(14.97f, 11.17f)
                    curveToRelative(-0.15f, -1.4f, -1.25f, -2.49f, -2.64f, -2.64f)
                    lineToRelative(2.64f, 2.64f)
                    close()
                }
            }.build().also { _visibilityOff = it }
        }

    private var _vpnKey: ImageVector? = null
    val VpnKey: ImageVector
        get() {
            _vpnKey?.let { return it }
            return ImageVector.Builder(
                name = "Rounded.VpnKey",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12.65f, 10f)
                    curveTo(11.7f, 7.31f, 8.9f, 5.5f, 5.77f, 6.12f)
                    curveToRelative(-2.29f, 0.46f, -4.15f, 2.29f, -4.63f, 4.58f)
                    curveTo(0.32f, 14.57f, 3.26f, 18f, 7f, 18f)
                    curveToRelative(2.61f, 0f, 4.83f, -1.67f, 5.65f, -4f)
                    horizontalLineTo(17f)
                    verticalLineToRelative(2f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    reflectiveCurveToRelative(2f, -0.9f, 2f, -2f)
                    verticalLineToRelative(-2f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f)
                    horizontalLineToRelative(-8.35f)
                    close()
                    moveTo(7f, 14f)
                    curveToRelative(-1.1f, 0f, -2f, -0.9f, -2f, -2f)
                    reflectiveCurveToRelative(0.9f, -2f, 2f, -2f)
                    reflectiveCurveToRelative(2f, 0.9f, 2f, 2f)
                    reflectiveCurveToRelative(-0.9f, 2f, -2f, 2f)
                    close()
                }
            }.build().also { _vpnKey = it }
        }
}
