package com.samiy.financemanager.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Crisp 24x24 contextual Material-style vector icons for transaction subcategories (zero icon-pack bloat). */
object CategoryIcons {

    private var _restaurant: ImageVector? = null
    val Restaurant: ImageVector
        get() {
            _restaurant?.let { return it }
            return ImageVector.Builder("Restaurant", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    // Fork + Knife
                    moveTo(11f, 9f)
                    horizontalLineTo(9f)
                    verticalLineTo(2f)
                    horizontalLineTo(7f)
                    verticalLineTo(9f)
                    horizontalLineTo(5f)
                    verticalLineTo(2f)
                    horizontalLineTo(3f)
                    verticalLineTo(9f)
                    curveToRelative(0f, 2.12f, 1.66f, 3.84f, 3.75f, 3.97f)
                    verticalLineTo(22f)
                    horizontalLineToRelative(2.5f)
                    verticalLineToRelative(-9.03f)
                    curveTo(11.34f, 12.84f, 13f, 11.12f, 13f, 9f)
                    verticalLineTo(2f)
                    horizontalLineToRelative(-2f)
                    verticalLineTo(9f)
                    close()
                    moveTo(16f, 6f)
                    verticalLineToRelative(8f)
                    horizontalLineToRelative(2.5f)
                    verticalLineToRelative(8f)
                    horizontalLineTo(21f)
                    verticalLineTo(2f)
                    curveToRelative(-2.76f, 0f, -5f, 2.24f, -5f, 4f)
                    close()
                }
            }.build().also { _restaurant = it }
        }

    private var _localCafe: ImageVector? = null
    val LocalCafe: ImageVector
        get() {
            _localCafe?.let { return it }
            return ImageVector.Builder("LocalCafe", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(20f, 3f)
                    horizontalLineTo(4f)
                    verticalLineToRelative(10f)
                    curveToRelative(0f, 2.21f, 1.79f, 4f, 4f, 4f)
                    horizontalLineToRelative(6f)
                    curveToRelative(2.21f, 0f, 4f, -1.79f, 4f, -4f)
                    verticalLineToRelative(-3f)
                    horizontalLineToRelative(2f)
                    curveToRelative(1.11f, 0f, 2f, -0.89f, 2f, -2f)
                    verticalLineTo(5f)
                    curveToRelative(0f, -1.11f, -0.89f, -2f, -2f, -2f)
                    close()
                    moveTo(20f, 8f)
                    horizontalLineToRelative(-2f)
                    verticalLineTo(5f)
                    horizontalLineToRelative(2f)
                    verticalLineToRelative(3f)
                    close()
                    moveTo(4f, 19f)
                    horizontalLineToRelative(16f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    horizontalLineTo(4f)
                    curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                    reflectiveCurveToRelative(0.45f, -1f, 1f, -1f)
                    close()
                }
            }.build().also { _localCafe = it }
        }

    private var _shoppingCart: ImageVector? = null
    val ShoppingCart: ImageVector
        get() {
            _shoppingCart?.let { return it }
            return ImageVector.Builder("ShoppingCart", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(7f, 18f)
                    curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f)
                    reflectiveCurveTo(5.9f, 22f, 7f, 22f)
                    reflectiveCurveToRelative(2f, -0.9f, 2f, -2f)
                    reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f)
                    close()
                    moveTo(1f, 2f)
                    verticalLineToRelative(2f)
                    horizontalLineToRelative(2f)
                    lineToRelative(3.6f, 7.59f)
                    lineToRelative(-1.35f, 2.45f)
                    curveToRelative(-0.16f, 0.28f, -0.25f, 0.61f, -0.25f, 0.96f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(12f)
                    verticalLineToRelative(-2f)
                    horizontalLineTo(7.42f)
                    curveToRelative(-0.14f, 0f, -0.25f, -0.11f, -0.25f, -0.25f)
                    lineToRelative(0.03f, -0.12f)
                    lineToRelative(0.9f, -1.63f)
                    horizontalLineToRelative(7.45f)
                    curveToRelative(0.75f, 0f, 1.41f, -0.41f, 1.75f, -1.03f)
                    lineToRelative(3.58f, -6.49f)
                    curveToRelative(0.37f, -0.66f, -0.11f, -1.48f, -0.87f, -1.48f)
                    horizontalLineTo(5.21f)
                    lineToRelative(-0.94f, -2f)
                    horizontalLineTo(1f)
                    close()
                    moveTo(17f, 18f)
                    curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f)
                    reflectiveCurveToRelative(0.89f, 2f, 1.99f, 2f)
                    reflectiveCurveToRelative(2f, -0.9f, 2f, -2f)
                    reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f)
                    close()
                }
            }.build().also { _shoppingCart = it }
        }

    private var _shoppingBag: ImageVector? = null
    val ShoppingBag: ImageVector
        get() {
            _shoppingBag?.let { return it }
            return ImageVector.Builder("ShoppingBag", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(18f, 6f)
                    horizontalLineToRelative(-2f)
                    curveToRelative(0f, -2.21f, -1.79f, -4f, -4f, -4f)
                    reflectiveCurveTo(8f, 3.79f, 8f, 6f)
                    horizontalLineTo(6f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(12f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(12f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    verticalLineTo(8f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    close()
                    moveTo(12f, 4f)
                    curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f)
                    horizontalLineToRelative(-4f)
                    curveToRelative(0f, -1.1f, 0.9f, -2f, 2f, -2f)
                    close()
                    moveTo(12f, 13f)
                    curveToRelative(-2.21f, 0f, -4f, -1.79f, -4f, -4f)
                    horizontalLineToRelative(2f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    reflectiveCurveToRelative(2f, -0.9f, 2f, -2f)
                    horizontalLineToRelative(2f)
                    curveToRelative(0f, 2.21f, -1.79f, 4f, -4f, 4f)
                    close()
                }
            }.build().also { _shoppingBag = it }
        }

    private var _home: ImageVector? = null
    val Home: ImageVector
        get() {
            _home?.let { return it }
            return ImageVector.Builder("Home", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(10f, 20f)
                    verticalLineToRelative(-6f)
                    horizontalLineToRelative(4f)
                    verticalLineToRelative(6f)
                    horizontalLineToRelative(5f)
                    verticalLineToRelative(-8f)
                    horizontalLineToRelative(3f)
                    lineTo(12f, 3f)
                    lineTo(2f, 12f)
                    horizontalLineToRelative(3f)
                    verticalLineToRelative(8f)
                    close()
                }
            }.build().also { _home = it }
        }

    private var _bolt: ImageVector? = null
    val Bolt: ImageVector
        get() {
            _bolt?.let { return it }
            return ImageVector.Builder("Bolt", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(11f, 21f)
                    horizontalLineToRelative(-1f)
                    lineToRelative(1f, -7f)
                    horizontalLineTo(7.5f)
                    curveToRelative(-0.88f, 0f, -0.33f, -0.75f, -0.31f, -0.78f)
                    curveTo(8.48f, 10.94f, 10.42f, 7.54f, 13.01f, 3f)
                    horizontalLineToRelative(1f)
                    lineToRelative(-1f, 7f)
                    horizontalLineToRelative(3.51f)
                    curveToRelative(0.4f, 0f, 0.62f, 0.19f, 0.4f, 0.66f)
                    curveTo(12.97f, 17.55f, 11f, 21f, 11f, 21f)
                    close()
                }
            }.build().also { _bolt = it }
        }

    private var _wifi: ImageVector? = null
    val Wifi: ImageVector
        get() {
            _wifi?.let { return it }
            return ImageVector.Builder("Wifi", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(1f, 9f)
                    lineToRelative(2f, 2f)
                    curveToRelative(4.97f, -4.97f, 13.03f, -4.97f, 18f, 0f)
                    lineToRelative(2f, -2f)
                    curveTo(16.93f, 2.93f, 7.08f, 2.93f, 1f, 9f)
                    close()
                    moveTo(9f, 17f)
                    lineToRelative(3f, 3f)
                    lineToRelative(3f, -3f)
                    curveToRelative(-1.65f, -1.66f, -4.34f, -1.66f, -6f, 0f)
                    close()
                    moveTo(5f, 13f)
                    lineToRelative(2f, 2f)
                    curveToRelative(2.76f, -2.76f, 7.24f, -2.76f, 10f, 0f)
                    lineToRelative(2f, -2f)
                    curveTo(15.14f, 9.14f, 8.87f, 9.14f, 5f, 13f)
                    close()
                }
            }.build().also { _wifi = it }
        }

    private var _smartphone: ImageVector? = null
    val Smartphone: ImageVector
        get() {
            _smartphone?.let { return it }
            return ImageVector.Builder("Smartphone", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(17f, 1.01f)
                    lineTo(7f, 1f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(18f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(10f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    verticalLineTo(3f)
                    curveToRelative(0f, -1.1f, -0.9f, -1.99f, -2f, -1.99f)
                    close()
                    moveTo(17f, 19f)
                    horizontalLineTo(7f)
                    verticalLineTo(5f)
                    horizontalLineToRelative(10f)
                    verticalLineToRelative(14f)
                    close()
                }
            }.build().also { _smartphone = it }
        }

    private var _directionsCar: ImageVector? = null
    val DirectionsCar: ImageVector
        get() {
            _directionsCar?.let { return it }
            return ImageVector.Builder("DirectionsCar", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(18.92f, 6.01f)
                    curveTo(18.72f, 5.42f, 18.16f, 5f, 17.5f, 5f)
                    horizontalLineToRelative(-11f)
                    curveToRelative(-0.66f, 0f, -1.21f, 0.42f, -1.42f, 1.01f)
                    lineTo(3f, 12f)
                    verticalLineToRelative(8f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(1f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-1f)
                    horizontalLineToRelative(12f)
                    verticalLineToRelative(1f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(1f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineToRelative(-8f)
                    lineToRelative(-2.08f, -5.99f)
                    close()
                    moveTo(6.5f, 16f)
                    curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f)
                    reflectiveCurveTo(5.67f, 13f, 6.5f, 13f)
                    reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                    reflectiveCurveTo(7.33f, 16f, 6.5f, 16f)
                    close()
                    moveTo(17.5f, 16f)
                    curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f)
                    reflectiveCurveToRelative(0.67f, -1.5f, 1.5f, -1.5f)
                    reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                    reflectiveCurveToRelative(-0.67f, 1.5f, -1.5f, 1.5f)
                    close()
                    moveTo(5f, 11f)
                    lineToRelative(1.5f, -4.5f)
                    horizontalLineToRelative(11f)
                    lineTo(19f, 11f)
                    horizontalLineTo(5f)
                    close()
                }
            }.build().also { _directionsCar = it }
        }

    private var _localGasStation: ImageVector? = null
    val LocalGasStation: ImageVector
        get() {
            _localGasStation?.let { return it }
            return ImageVector.Builder("LocalGasStation", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(19.77f, 7.23f)
                    lineToRelative(0.01f, -0.01f)
                    lineToRelative(-3.72f, -3.72f)
                    lineTo(15f, 4.56f)
                    lineToRelative(2.11f, 2.11f)
                    curveToRelative(-0.94f, 0.36f, -1.61f, 1.26f, -1.61f, 2.33f)
                    curveToRelative(0f, 1.38f, 1.12f, 2.5f, 2.5f, 2.5f)
                    curveToRelative(0.36f, 0f, 0.69f, -0.08f, 1f, -0.21f)
                    verticalLineToRelative(7.21f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f)
                    reflectiveCurveToRelative(-1f, -0.45f, -1f, -1f)
                    verticalLineTo(14f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    horizontalLineToRelative(-1f)
                    verticalLineTo(5f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    horizontalLineTo(6f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(16f)
                    horizontalLineToRelative(10f)
                    verticalLineToRelative(-7.5f)
                    horizontalLineToRelative(1.5f)
                    verticalLineToRelative(5f)
                    curveToRelative(0f, 1.38f, 1.12f, 2.5f, 2.5f, 2.5f)
                    reflectiveCurveToRelative(2.5f, -1.12f, 2.5f, -2.5f)
                    verticalLineTo(9f)
                    curveToRelative(0f, -0.69f, -0.28f, -1.32f, -0.73f, -1.77f)
                    close()
                    moveTo(12f, 10f)
                    horizontalLineTo(6f)
                    verticalLineTo(5f)
                    horizontalLineToRelative(6f)
                    verticalLineToRelative(5f)
                    close()
                }
            }.build().also { _localGasStation = it }
        }

    private var _flight: ImageVector? = null
    val Flight: ImageVector
        get() {
            _flight?.let { return it }
            return ImageVector.Builder("Flight", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(21f, 16f)
                    verticalLineToRelative(-2f)
                    lineToRelative(-8f, -5f)
                    verticalLineTo(3.5f)
                    curveToRelative(0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
                    reflectiveCurveTo(10f, 2.67f, 10f, 3.5f)
                    verticalLineTo(9f)
                    lineToRelative(-8f, 5f)
                    verticalLineToRelative(2f)
                    lineToRelative(8f, -2.5f)
                    verticalLineTo(19f)
                    lineToRelative(-2f, 1.5f)
                    verticalLineTo(22f)
                    lineToRelative(3.5f, -1f)
                    lineToRelative(3.5f, 1f)
                    verticalLineToRelative(-1.5f)
                    lineTo(13f, 19f)
                    verticalLineToRelative(-5.5f)
                    lineToRelative(8f, 2.5f)
                    close()
                }
            }.build().also { _flight = it }
        }

    private var _train: ImageVector? = null
    val Train: ImageVector
        get() {
            _train?.let { return it }
            return ImageVector.Builder("Train", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 2f)
                    curveToRelative(-4f, 0f, -8f, 0.5f, -8f, 4f)
                    verticalLineToRelative(9.5f)
                    curveTo(4f, 17.43f, 5.57f, 19f, 7.5f, 19f)
                    lineTo(6f, 20.5f)
                    verticalLineToRelative(0.5f)
                    horizontalLineToRelative(2.23f)
                    lineToRelative(2f, -2f)
                    horizontalLineTo(14f)
                    lineToRelative(2f, 2f)
                    horizontalLineToRelative(2f)
                    verticalLineToRelative(-0.5f)
                    lineTo(16.5f, 19f)
                    curveToRelative(1.93f, 0f, 3.5f, -1.57f, 3.5f, -3.5f)
                    verticalLineTo(6f)
                    curveToRelative(0f, -3.5f, -3.58f, -4f, -8f, -4f)
                    close()
                    moveTo(7.5f, 17f)
                    curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f)
                    reflectiveCurveTo(6.67f, 14f, 7.5f, 14f)
                    reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                    reflectiveCurveTo(8.33f, 17f, 7.5f, 17f)
                    close()
                    moveTo(11f, 10f)
                    horizontalLineTo(6f)
                    verticalLineTo(6f)
                    horizontalLineToRelative(5f)
                    verticalLineToRelative(4f)
                    close()
                    moveTo(13f, 10f)
                    verticalLineTo(6f)
                    horizontalLineToRelative(5f)
                    verticalLineToRelative(4f)
                    horizontalLineToRelative(-5f)
                    close()
                    moveTo(16.5f, 17f)
                    curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f)
                    reflectiveCurveToRelative(0.67f, -1.5f, 1.5f, -1.5f)
                    reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                    reflectiveCurveToRelative(-0.67f, 1.5f, -1.5f, 1.5f)
                    close()
                }
            }.build().also { _train = it }
        }

    private var _medicalServices: ImageVector? = null
    val MedicalServices: ImageVector
        get() {
            _medicalServices?.let { return it }
            return ImageVector.Builder("MedicalServices", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(20f, 6f)
                    horizontalLineToRelative(-4f)
                    verticalLineTo(4f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    horizontalLineToRelative(-4f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(2f)
                    horizontalLineTo(4f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(12f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(16f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    verticalLineTo(8f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    close()
                    moveTo(10f, 4f)
                    horizontalLineToRelative(4f)
                    verticalLineToRelative(2f)
                    horizontalLineToRelative(-4f)
                    verticalLineTo(4f)
                    close()
                    moveTo(16f, 15f)
                    horizontalLineToRelative(-3f)
                    verticalLineToRelative(3f)
                    horizontalLineToRelative(-2f)
                    verticalLineToRelative(-3f)
                    horizontalLineTo(8f)
                    verticalLineToRelative(-2f)
                    horizontalLineToRelative(3f)
                    verticalLineToRelative(-3f)
                    horizontalLineToRelative(2f)
                    verticalLineToRelative(3f)
                    horizontalLineToRelative(3f)
                    verticalLineToRelative(2f)
                    close()
                }
            }.build().also { _medicalServices = it }
        }

    private var _fitnessCenter: ImageVector? = null
    val FitnessCenter: ImageVector
        get() {
            _fitnessCenter?.let { return it }
            return ImageVector.Builder("FitnessCenter", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(20.57f, 14.86f)
                    lineTo(22f, 13.43f)
                    lineTo(20.57f, 12f)
                    lineTo(17f, 15.57f)
                    lineTo(8.43f, 7f)
                    lineTo(12f, 3.43f)
                    lineTo(10.57f, 2f)
                    lineTo(9.14f, 3.43f)
                    lineTo(7.71f, 2f)
                    lineTo(5.57f, 4.14f)
                    lineTo(4.14f, 2.71f)
                    lineTo(2.71f, 4.14f)
                    lineToRelative(1.43f, 1.43f)
                    lineTo(2f, 7.71f)
                    lineToRelative(1.43f, 1.43f)
                    lineTo(2f, 10.57f)
                    lineTo(3.43f, 12f)
                    lineTo(7f, 8.43f)
                    lineTo(15.57f, 17f)
                    lineTo(12f, 20.57f)
                    lineTo(13.43f, 22f)
                    lineToRelative(1.43f, -1.43f)
                    lineTo(16.29f, 22f)
                    lineToRelative(2.14f, -2.14f)
                    lineToRelative(1.43f, 1.43f)
                    lineToRelative(1.43f, -1.43f)
                    lineToRelative(-1.43f, -1.43f)
                    lineTo(22f, 16.29f)
                    close()
                }
            }.build().also { _fitnessCenter = it }
        }

    private var _movie: ImageVector? = null
    val Movie: ImageVector
        get() {
            _movie?.let { return it }
            return ImageVector.Builder("Movie", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(18f, 4f)
                    lineToRelative(2f, 4f)
                    horizontalLineToRelative(-3f)
                    lineToRelative(-2f, -4f)
                    horizontalLineToRelative(-2f)
                    lineToRelative(2f, 4f)
                    horizontalLineToRelative(-3f)
                    lineToRelative(-2f, -4f)
                    horizontalLineTo(8f)
                    lineToRelative(2f, 4f)
                    horizontalLineTo(7f)
                    lineTo(5f, 4f)
                    horizontalLineTo(4f)
                    curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f)
                    lineTo(2f, 18f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(16f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    verticalLineTo(4f)
                    horizontalLineToRelative(-4f)
                    close()
                }
            }.build().also { _movie = it }
        }

    private var _cardGiftcard: ImageVector? = null
    val CardGiftcard: ImageVector
        get() {
            _cardGiftcard?.let { return it }
            return ImageVector.Builder("CardGiftcard", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(20f, 6f)
                    horizontalLineToRelative(-2.18f)
                    curveToRelative(0.11f, -0.31f, 0.18f, -0.65f, 0.18f, -1f)
                    curveToRelative(0f, -1.66f, -1.34f, -3f, -3f, -3f)
                    curveToRelative(-1.05f, 0f, -1.96f, 0.54f, -2.5f, 1.35f)
                    lineToRelative(-0.5f, 0.67f)
                    lineToRelative(-0.5f, -0.68f)
                    curveTo(10.96f, 2.54f, 10.05f, 2f, 9f, 2f)
                    curveTo(7.34f, 2f, 6f, 3.34f, 6f, 5f)
                    curveToRelative(0f, 0.35f, 0.07f, 0.69f, 0.18f, 1f)
                    horizontalLineTo(4f)
                    curveToRelative(-1.11f, 0f, -1.99f, 0.89f, -1.99f, 2f)
                    lineTo(2f, 19f)
                    curveToRelative(0f, 1.11f, 0.89f, 2f, 2f, 2f)
                    horizontalLineToRelative(16f)
                    curveToRelative(1.11f, 0f, 2f, -0.89f, 2f, -2f)
                    verticalLineTo(8f)
                    curveToRelative(0f, -1.11f, -0.89f, -2f, -2f, -2f)
                    close()
                    moveTo(15f, 4f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    reflectiveCurveToRelative(-1f, -0.45f, -1f, -1f)
                    reflectiveCurveToRelative(0.45f, -1f, 1f, -1f)
                    close()
                    moveTo(9f, 4f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                    reflectiveCurveToRelative(-1f, -0.45f, -1f, -1f)
                    reflectiveCurveToRelative(0.45f, -1f, 1f, -1f)
                    close()
                    moveTo(20f, 19f)
                    horizontalLineTo(4f)
                    verticalLineToRelative(-2f)
                    horizontalLineToRelative(16f)
                    verticalLineToRelative(2f)
                    close()
                    moveTo(20f, 14f)
                    horizontalLineTo(4f)
                    verticalLineTo(8f)
                    horizontalLineToRelative(5.08f)
                    lineTo(7f, 10.83f)
                    lineTo(8.62f, 12f)
                    lineTo(11f, 8.76f)
                    lineToRelative(1f, -1.36f)
                    lineToRelative(1f, 1.36f)
                    lineTo(15.38f, 12f)
                    lineTo(17f, 10.83f)
                    lineTo(14.92f, 8f)
                    horizontalLineTo(20f)
                    verticalLineToRelative(6f)
                    close()
                }
            }.build().also { _cardGiftcard = it }
        }

    private var _contentCut: ImageVector? = null
    val ContentCut: ImageVector
        get() {
            _contentCut?.let { return it }
            return ImageVector.Builder("ContentCut", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(9.64f, 7.64f)
                    curveToRelative(0.23f, -0.5f, 0.36f, -1.05f, 0.36f, -1.64f)
                    curveToRelative(0f, -2.21f, -1.79f, -4f, -4f, -4f)
                    reflectiveCurveTo(2f, 3.79f, 2f, 6f)
                    reflectiveCurveToRelative(1.79f, 4f, 4f, 4f)
                    curveToRelative(0.59f, 0f, 1.14f, -0.13f, 1.64f, -0.36f)
                    lineTo(10f, 12f)
                    lineToRelative(-2.36f, 2.36f)
                    curveTo(7.14f, 14.13f, 6.59f, 14f, 6f, 14f)
                    curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f)
                    reflectiveCurveToRelative(1.79f, 4f, 4f, 4f)
                    reflectiveCurveToRelative(4f, -1.79f, 4f, -4f)
                    curveToRelative(0f, -0.59f, -0.13f, -1.14f, -0.36f, -1.64f)
                    lineTo(12f, 14f)
                    lineToRelative(7f, 7f)
                    horizontalLineToRelative(3f)
                    verticalLineToRelative(-1f)
                    lineTo(9.64f, 7.64f)
                    close()
                    moveTo(6f, 8f)
                    curveToRelative(-1.1f, 0f, -2f, -0.89f, -2f, -2f)
                    reflectiveCurveToRelative(0.9f, -2f, 2f, -2f)
                    reflectiveCurveToRelative(2f, 0.89f, 2f, 2f)
                    reflectiveCurveToRelative(-0.9f, 2f, -2f, 2f)
                    close()
                    moveTo(6f, 20f)
                    curveToRelative(-1.1f, 0f, -2f, -0.89f, -2f, -2f)
                    reflectiveCurveToRelative(0.9f, -2f, 2f, -2f)
                    reflectiveCurveToRelative(2f, 0.89f, 2f, 2f)
                    reflectiveCurveToRelative(-0.9f, 2f, -2f, 2f)
                    close()
                    moveTo(19f, 3f)
                    lineToRelative(-6f, 6f)
                    lineToRelative(2f, 2f)
                    lineToRelative(7f, -7f)
                    verticalLineTo(3f)
                    horizontalLineToRelative(-3f)
                    close()
                }
            }.build().also { _contentCut = it }
        }

    private var _accountBalanceWallet: ImageVector? = null
    val AccountBalanceWallet: ImageVector
        get() {
            _accountBalanceWallet?.let { return it }
            return ImageVector.Builder("AccountBalanceWallet", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(21f, 18f)
                    verticalLineToRelative(1f)
                    curveToRelative(0f, 1.1f, -0.9f, 2f, -2f, 2f)
                    horizontalLineTo(5f)
                    curveToRelative(-1.11f, 0f, -2f, -0.9f, -2f, -2f)
                    verticalLineTo(5f)
                    curveToRelative(0f, -1.1f, 0.89f, -2f, 2f, -2f)
                    horizontalLineToRelative(14f)
                    curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f)
                    verticalLineToRelative(1f)
                    horizontalLineToRelative(-9f)
                    curveToRelative(-1.11f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(8f)
                    curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f)
                    horizontalLineToRelative(9f)
                    close()
                    moveTo(12f, 16f)
                    horizontalLineToRelative(10f)
                    verticalLineTo(8f)
                    horizontalLineTo(12f)
                    verticalLineToRelative(8f)
                    close()
                    moveTo(16f, 13.5f)
                    curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f)
                    reflectiveCurveToRelative(0.67f, -1.5f, 1.5f, -1.5f)
                    reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                    reflectiveCurveToRelative(-0.67f, 1.5f, -1.5f, 1.5f)
                    close()
                }
            }.build().also { _accountBalanceWallet = it }
        }

    private var _work: ImageVector? = null
    val Work: ImageVector
        get() {
            _work?.let { return it }
            return ImageVector.Builder("Work", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(20f, 6f)
                    horizontalLineToRelative(-4f)
                    verticalLineTo(4f)
                    curveToRelative(0f, -1.11f, -0.89f, -2f, -2f, -2f)
                    horizontalLineToRelative(-4f)
                    curveToRelative(-1.11f, 0f, -2f, 0.89f, -2f, 2f)
                    verticalLineToRelative(2f)
                    horizontalLineTo(4f)
                    curveToRelative(-1.11f, 0f, -1.99f, 0.89f, -1.99f, 2f)
                    lineTo(2f, 19f)
                    curveToRelative(0f, 1.11f, 0.89f, 2f, 2f, 2f)
                    horizontalLineToRelative(16f)
                    curveToRelative(1.11f, 0f, 2f, -0.89f, 2f, -2f)
                    verticalLineTo(8f)
                    curveToRelative(0f, -1.11f, -0.89f, -2f, -2f, -2f)
                    close()
                    moveTo(14f, 6f)
                    horizontalLineToRelative(-4f)
                    verticalLineTo(4f)
                    horizontalLineToRelative(4f)
                    verticalLineToRelative(2f)
                    close()
                }
            }.build().also { _work = it }
        }

    private var _payments: ImageVector? = null
    val Payments: ImageVector
        get() {
            _payments?.let { return it }
            return ImageVector.Builder("Payments", 24.dp, 24.dp, 24f, 24f).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(19f, 14f)
                    verticalLineTo(6f)
                    curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                    horizontalLineTo(3f)
                    curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                    verticalLineToRelative(8f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(14f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                    close()
                    moveTo(10f, 13f)
                    curveToRelative(-1.66f, 0f, -3f, -1.34f, -3f, -3f)
                    reflectiveCurveToRelative(1.34f, -3f, 3f, -3f)
                    reflectiveCurveToRelative(3f, 1.34f, 3f, 3f)
                    reflectiveCurveToRelative(-1.34f, 3f, -3f, 3f)
                    close()
                    moveTo(23f, 7f)
                    verticalLineToRelative(11f)
                    curveToRelative(0f, 1.1f, -0.9f, 2f, -2f, 2f)
                    horizontalLineTo(4f)
                    verticalLineToRelative(-2f)
                    horizontalLineToRelative(17f)
                    verticalLineTo(7f)
                    horizontalLineToRelative(2f)
                    close()
                }
            }.build().also { _payments = it }
        }
}
