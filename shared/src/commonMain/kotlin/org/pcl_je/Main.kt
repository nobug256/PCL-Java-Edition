package org.pcl_je

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInBounce
import androidx.compose.animation.core.EaseInCirc
import androidx.compose.animation.core.EaseInElastic
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseInOutExpo
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.skiaCanvas
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import org.jetbrains.skia.Data
import org.jetbrains.skia.Rect
import org.jetbrains.skia.svg.SVGDOM
import java.awt.Dimension


var selectedTab = mutableStateOf(PclTab.LAUNCH)
val longMaoBlue = Color(0xFF_2A_80_E3)
val longMaoGray = Color(0xFF_27282E)
val white = Color(0xFF_FFFFFF)

val backgroundColor: Array<Color> = arrayOf(Color(0xFF_021127),Color(0xFF_0C1422),Color(0xFF_050832))
val titleColor = longMaoBlue
val boxColor = longMaoGray
val textColor = white

val backgroundBrush : Brush =  Brush.linearGradient(
    colorStops = arrayOf(
        0.0f to backgroundColor[0],   // 右上
        0.5f to backgroundColor[1],     // 中间
        1.0f to backgroundColor[2]  // 左下
    ),
    start = Offset(Float.POSITIVE_INFINITY, 0f),   // 右上角
    end   = Offset(0f, Float.POSITIVE_INFINITY)    // 左下角
)

fun svgStringToPainter(svg: String, width: Float = 24f, height: Float = 24f): Painter {
    val svgDom = SVGDOM(Data.makeFromBytes(svg.encodeToByteArray()))

    svgDom.setContainerSize(width, height)

    svgDom.root?.let { root ->
        if (root.viewBox == null) {
            root.viewBox = Rect.makeXYWH(0f, 0f, width, height)
        }
    }

    return object : Painter() {
        override val intrinsicSize: Size = Size(width, height)
        override fun DrawScope.onDraw() {
            drawIntoCanvas { canvas ->
                svgDom.render(canvas.skiaCanvas)
            }
        }
    }
}

fun main() = application {

    val tintNormal = Color(0xFFFFFFFF)

    val controlIconSize = 13.0f

    val animationTimerMap: HashMap<String, Double> = hashMapOf()

    animationTimerMap["@Control.close.hover"] = 0.0

    Window(
        onCloseRequest = ::exitApplication,
        title = "PCL Java Edition",
        undecorated = true,
        transparent = true,
    ) {

        window.minimumSize = Dimension(800, 450)


        // 外 padding
        Box(modifier = Modifier.padding(8.dp)) {
            // 主窗口
            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                .background( brush = backgroundBrush)
            ) {
                var selectedTab by remember { mutableStateOf(PclTab.LAUNCH) }

                // = 标题栏 =
                WindowDraggableArea {
                    val title = Box(
                        modifier = Modifier
                            .height(48.dp)
                            .fillMaxWidth()
                            .background(titleColor)
                            .align(Alignment.CenterStart)
                    ) {


                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .padding(horizontal = 10.dp)
                                .background(Color.Transparent)
                                .align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            PclTab.entries.forEach { tab ->
                                val isSelected = selectedTab == tab
                                var svg = ""
                                val iconSize = 18.0f
                                when (tab) {
                                    PclTab.SETTINGS -> {
                                        svg = "<?xml version=\"1.0\" standalone=\"no\"?><!DOCTYPE svg PUBLIC \"-//W3C//DTD SVG 1.1//EN\" \"http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd\"><svg t=\"1797921336371\" class=\"icon\" viewBox=\"0 0 1024 1024\" version=\"1.1\" xmlns=\"http://www.w3.org/2000/svg\" p-id=\"8461\" width=\"$iconSize\" height=\"$iconSize\" xmlns:xlink=\"http://www.w3.org/1999/xlink\"><path d=\"M463.36 149.211l-21.504 3.146-7.607 1.901a57.417 57.417 0 0 0-39.497 43.667l-8.923 45.348-0.659 0.366a316.312 316.312 0 0 0-52.15 28.599l-1.39 0.95-47.836-16.09a59.465 59.465 0 0 0-57.417 10.97l-6.729 6.803a362.277 362.277 0 0 0-61.806 95.378l-8.045 19.749-2.195 7.607a56.32 56.32 0 0 0 19.749 55.734l37.595 30.428-1.024 11.995a287.525 287.525 0 0 0-0.439 16.238l0.44 16.238 1.023 11.922-37.449 30.354a56.247 56.247 0 0 0-19.822 56.028l2.926 9.289c13.532 35.767 32.476 68.754 56.466 98.523l13.898 16.311 5.558 5.34c15.58 13.165 37.303 17.48 57.052 10.971l48.128-16.238 1.39 1.024c16.457 11.191 33.938 20.773 52.662 28.819l8.997 45.568c4.023 20.845 19.53 37.302 39.497 43.593l9.728 2.194a405.211 405.211 0 0 0 113.591 3.218l24.65-3.584 7.68-1.828a57.417 57.417 0 0 0 39.496-43.667l8.777-45.129 0.732-0.292a313.576 313.576 0 0 0 52.663-28.745l1.243-1.098 47.543 16.092c19.895 6.583 41.765 2.34 57.344-10.972l6.875-6.948c25.82-28.818 46.52-60.855 61.733-95.378l8.046-19.749 2.267-7.534a56.32 56.32 0 0 0-19.748-55.588l-37.01-29.989 1.096-12.507c0.293-5.413 0.44-10.825 0.44-16.238l-0.44-16.238-1.097-12.58 36.864-29.843a56.247 56.247 0 0 0 19.749-55.954l-2.853-9.362a358.107 358.107 0 0 0-56.466-98.45l-13.97-16.311-5.56-5.34a59.538 59.538 0 0 0-57.05-10.971l-47.69 16.018-1.463-1.024a312.832 312.832 0 0 0-34.377-20.26l-18.87-8.778-8.778-45.129a57.71 57.71 0 0 0-47.104-45.495l-2.12-0.365a407.918 407.918 0 0 0-116.737-2.78z m86.674 65.683l15.287 2.194 14.702 75.19 17.847 6.364a246.155 246.155 0 0 1 68.973 37.669l14.044 10.971 76.068-25.6 10.021 11.703c14.994 19.017 27.575 39.497 37.376 61.367l4.827 11.557-60.854 49.298 3.291 19.163a219.721 219.721 0 0 1 0 74.533l-3.291 19.236 60.708 49.152-4.754 11.703a293.157 293.157 0 0 1-37.376 61.22l-9.948 11.63-76.068-25.6-14.117 11.045c-20.626 16.092-43.74 28.745-68.9 37.669l-17.847 6.363-14.702 75.191 3.292-0.439a337.335 337.335 0 0 1-56.54 4.754l-19.017-0.512a339.017 339.017 0 0 1-19.017-1.609l-15.36-2.267-14.629-75.41-17.92-6.364a244.81 244.81 0 0 1-68.315-37.522l-14.117-10.972-76.58 25.747-9.948-11.776a292.498 292.498 0 0 1-37.376-61.294l-4.9-11.703 61.586-49.664-3.365-19.236a212.992 212.992 0 0 1 0-73.363l3.365-19.236-61.586-49.737 4.9-11.703c9.801-21.65 22.382-42.204 37.45-61.22l9.874-11.85 76.58 25.82 14.117-10.972c20.553-15.945 43.593-28.526 68.388-37.522l17.774-6.29 14.775-75.484-3.291 0.512a340.7 340.7 0 0 1 94.573-2.633z\" p-id=\"8462\" fill=\"#FFFFFF\"></path><path d=\"M512 365.714a146.286 146.286 0 1 1 0 292.572 146.286 146.286 0 0 1 0-292.572z m0 48.787a97.5 97.5 0 1 0 0 194.998 97.5 97.5 0 0 0 0-194.998z\" p-id=\"8463\" fill=\"#FFFFFF\"></path></svg>"
                                    }
                                    PclTab.DOWNLOAD -> {
                                        svg = "<?xml version=\"1.0\" standalone=\"no\"?><!DOCTYPE svg PUBLIC \"-//W3C//DTD SVG 1.1//EN\" \"http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd\"><svg t=\"1797921662507\" class=\"icon\" viewBox=\"0 0 1156 1024\" version=\"1.1\" xmlns=\"http://www.w3.org/2000/svg\" p-id=\"2980\" width=\"${iconSize*(51/48)}\" height=\"$iconSize\" xmlns:xlink=\"http://www.w3.org/1999/xlink\"><path d=\"M519.08910394 692.90563351a95.32629739 95.32629739 0 0 0 134.72239059 0l206.3702071-206.37020627a40.82496653 40.82496653 0 0 0-57.66526566-57.76732809L627.37732861 603.90720652V130.94996653a40.82496653 40.82496653 0 0 0-81.64993386 0v473.05930242L370.38416333 428.66603671a40.82496653 40.82496653 0 0 0-57.66526566 57.76732811z\" p-id=\"2981\" fill=\"#FFFFFF\"></path><path d=\"M1021.84856953 634.42386917a40.82496653 40.82496653 0 0 0-40.82496653 40.82496653V784.14943418a68.07563196 68.07563196 0 0 1-67.97356953 68.07563195h-653.19946765A68.07563196 68.07563196 0 0 1 191.77493386 784.14943418V675.2488357a40.82496653 40.82496653 0 0 0-81.64993386 0V784.14943418a149.72556582 149.72556582 0 0 0 149.72556582 149.72556582h653.19946765A149.62350339 149.62350339 0 0 0 1062.67353603 784.14943418V675.2488357a40.82496653 40.82496653 0 0 0-40.82496651-40.82496653z\" p-id=\"2982\" fill=\"#FFFFFF\"></path></svg>"
                                    }
                                    PclTab.TOOLS -> {
                                        svg = "<?xml version=\"1.0\" standalone=\"no\"?><!DOCTYPE svg PUBLIC \"-//W3C//DTD SVG 1.1//EN\" \"http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd\"><svg t=\"1797922021506\" class=\"icon\" viewBox=\"0 0 1024 1024\" version=\"1.1\" xmlns=\"http://www.w3.org/2000/svg\" p-id=\"14868\" xmlns:xlink=\"http://www.w3.org/1999/xlink\" width=\"$iconSize\" height=\"$iconSize\"><path d=\"M384 341.333333a298.666667 298.666667 0 0 1 421.632-272.213333 42.666667 42.666667 0 0 1 12.586667 68.992l-121.088 121.130667c-8.96 8.96-13.824 13.866667-17.066667 17.664l-0.384 0.426666 0.384 0.426667c3.242667 3.84 8.106667 8.746667 17.066667 17.664l31.445333 31.488c8.96 8.96 13.866667 13.781333 17.664 17.066667l0.426667 0.341333 0.426666-0.384c3.84-3.242667 8.746667-8.106667 17.664-17.066667l121.130667-121.088a42.666667 42.666667 0 0 1 69.034667 12.586667 298.666667 298.666667 0 0 1-343.168 413.141333 665.045333 665.045333 0 0 0-24.874667-5.717333 389.205333 389.205333 0 0 0-12.8 12.458667l-266.581333 266.581333a133.162667 133.162667 0 1 1-188.330667-188.330667l266.581333-266.581333c6.144-6.144 9.6-9.6 11.946667-12.245333l0.512-0.554667a660.821333 660.821333 0 0 0-5.717333-24.917333A299.264 299.264 0 0 1 384 341.333333z m298.666667-213.333333a213.333333 213.333333 0 0 0-207.274667 264.021333l0.213333 0.853334c2.346667 9.728 4.437333 18.261333 5.802667 25.173333 1.322667 6.528 2.901333 15.530667 2.261333 24.917333-0.853333 12.714667-3.498667 22.101333-9.386666 33.408-6.229333 12.074667-16.853333 22.613333-25.6 31.317334l-2.602667 2.56-266.581333 266.581333a47.829333 47.829333 0 0 0 67.669333 67.669333l266.581333-266.581333 2.56-2.56c8.704-8.789333 19.242667-19.413333 31.317334-25.642667 11.306667-5.888 20.693333-8.533333 33.408-9.386666 9.386667-0.64 18.346667 0.938667 24.917333 2.261333 6.912 1.365333 15.445333 3.413333 25.173333 5.802667l0.853334 0.213333a213.333333 213.333333 0 0 0 262.741333-230.997333l-70.570667 70.570666c-7.637333 7.637333-15.018667 15.061333-21.802666 20.821334a86.272 86.272 0 0 1-29.312 17.152 85.333333 85.333333 0 0 1-52.736 0 86.229333 86.229333 0 0 1-29.312-17.152 391.296 391.296 0 0 1-21.76-20.821334l-33.408-33.365333a391.978667 391.978667 0 0 1-20.821334-21.845333 86.272 86.272 0 0 1-17.152-29.269334 85.333333 85.333333 0 0 1 0-52.736c4.010667-12.373333 10.837333-21.845333 17.152-29.269333 5.76-6.826667 13.226667-14.208 20.821334-21.845333l70.528-70.570667A216.149333 216.149333 0 0 0 682.666667 128z m-283.733334 308.437333a11.690667 11.690667 0 0 0-0.213333 0.682667v0.085333a12.501333 12.501333 0 0 0-0.213333 0.725334v0.042666\" p-id=\"14869\"></path></svg>"
                                    }
                                    PclTab.LAUNCH -> {
                                        svg = "<?xml version=\"1.0\" standalone=\"no\"?><!DOCTYPE svg PUBLIC \"-//W3C//DTD SVG 1.1//EN\" \"http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd\"><svg t=\"1797922910726\" class=\"icon\" viewBox=\"0 0 1024 1024\" version=\"1.1\" xmlns=\"http://www.w3.org/2000/svg\" p-id=\"23659\" xmlns:xlink=\"http://www.w3.org/1999/xlink\" width=\"${iconSize*0.9}\" height=\"${iconSize*0.9}\"><path d=\"M924.059071 466.804651c-1.883153-38.201592-23.71703-72.597407-57.490703-90.554597L259.482496 50.839124c-33.877363-18.192668-74.843143-17.130342-107.729759 2.796968-33.221771 19.646342-53.365827 55.596846-52.777802 94.190454l4.364367 729.352372c-0.058869 40.135587 22.20917 76.970471 57.771671 95.578569a105.509444 105.509444 0 0 0 50.897993 12.778685 110.309981 110.309981 0 0 0 61.222223-18.838225l602.848609-404.13076c31.703207-21.277962 49.913268-57.630518 47.979273-95.762536z m-746.979759 459.647329l1.345969-832.288954 692.623186 371.223406-693.969155 461.065548z m50.880599-79.727969\" p-id=\"23660\" fill=\"#FFFFFF\"></path></svg>"
                                    }
                                }
                                Button(
                                    onClick = { selectedTab = tab },
                                    modifier = Modifier
                                        .widthIn(min = 64.dp)
                                        .padding(horizontal = 4.dp)
                                    ,
                                    width = 64.dp,
                                    height = 30.dp,
                                    text = tab.title,
                                    textColor = if (isSelected) longMaoBlue else white,
                                    textFontSize = 13.sp,
                                    textFontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    backgroundColor = if (isSelected) Color.White else titleColor,
                                    hoverColor = if (isSelected) Color.Black.copy(alpha = 0.06f)
                                    else Color.White.copy(alpha = 0.12f),
                                    pressColor = if (isSelected) Color.Black.copy(alpha = 0.12f)
                                    else Color.White.copy(alpha = 0.24f),
                                    borderWidth = 0.dp, // 导航 Tab 通常不需要边框
                                    borderColor = Color.White.copy(alpha = 0F),
                                    shape = RoundedCornerShape(50),
                                    hoverExpandMillis = 180,
                                    svgStr = svg,
                                    svgWidth = if (tab == PclTab.LAUNCH) iconSize*0.9f else iconSize,
                                    svgHeight = if (tab == PclTab.LAUNCH) iconSize*0.9f else iconSize,
                                    svgTintColor = if (!isSelected) Color.White else titleColor
                                )
                            }

                        }

                        Text("PCL Java Edition",
                            modifier= Modifier
                                .padding(start = 30.dp)
                                .offset(y=(-2).dp)
                                .align(Alignment.CenterStart),
                            fontSize = 20.sp,
                            color = white
                        )

                        RippleBox(
                            modifier = Modifier
                                .padding(end = 44.dp)
                                .size(controlIconSize.dp + 15.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .align(Alignment.CenterEnd),
                            onClick = {}
                        ) {
                            Image(
                                painter = svgStringToPainter(
                                    svg =  """<?xml version="1.0" standalone="no"?>
                                            |<!DOCTYPE svg PUBLIC "-//W3C//DTD SVG 1.1//EN" "http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd">
                                            |<svg t="1797901376845" class="icon" viewBox="0 0 1024 1024" version="1.1" xmlns="http://www.w3.org/2000/svg" p-id="5311" xmlns:xlink="http://www.w3.org/1999/xlink" width="$controlIconSize" height="$controlIconSize">
                                            |<path d="M923 571H130.7c-27.6 0-50-22.4-50-50s22.4-50 50-50H923c27.6 0 50 22.4 50 50s-22.4 50-50 50z" fill="#FFFFFF" p-id="5312">
                                            |</path>
                                            |</svg>""".trimMargin(),
                                    width = controlIconSize,
                                    height = controlIconSize
                                ),
                                contentDescription = "Minimize",
                                colorFilter = ColorFilter.tint(
                                    tintNormal
                                ),
                                modifier = Modifier
                                    .size(controlIconSize.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .align(Alignment.Center)
                                    .clickable(
                                        interactionSource = null,
                                        indication = null
                                    ) { exitApplication() }
                            )
                        }

                        RippleBox(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(controlIconSize.dp + 15.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .align(Alignment.CenterEnd),
                            onClick = {}
                        ) {
                            Image(
                                painter = svgStringToPainter(
                                    svg = "<?xml version=\"1.0\" standalone=\"no\"?>" +
                                            "<!DOCTYPE svg PUBLIC \"-//W3C//DTD SVG 1.1//EN\" \"http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd\">" +
                                            "<svg t=\"1797839899099\" class=\"icon\" viewBox=\"0 0 1024 1024\" version=\"1.1\" xmlns=\"http://www.w3.org/2000/svg\" p-id=\"5452\" xmlns:xlink=\"http://www.w3.org/1999/xlink\" width=\"${controlIconSize}\" height=\"${controlIconSize}\">" +
                                            "<path d=\"M587.19 506.246l397.116-397.263a52.029 52.029 0 0 0 0-73.143l-2.194-2.194a51.98 51.98 0 0 0-73.143 0l-397.068 397.8-397.068-397.8a51.98 51.98 0 0 0-73.143 0l-2.146 2.194a51.054 51.054 0 0 0 0 73.143l397.069 397.263L39.544 903.461a52.029 52.029 0 0 0 0 73.142l2.146 2.195a51.98 51.98 0 0 0 73.143 0L511.9 581.583l397.068 397.215a51.98 51.98 0 0 0 73.143 0l2.194-2.146a52.029 52.029 0 0 0 0-73.143L587.19 506.246z\" p-id=\"5453\" fill=\"#FFFFFFFF\">" +
                                            "</path>" +
                                            "</svg>",
                                    width = controlIconSize,
                                    height = controlIconSize
                                ),
                                contentDescription = "Close",
                                colorFilter = ColorFilter.tint(
                                    tintNormal
                                ),
                                modifier = Modifier
                                    .size(controlIconSize.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .align(Alignment.Center)
                                    .clickable(
                                        interactionSource = null,
                                        indication = null
                                    ) { exitApplication() }
                            )
                        }
                    }
                }

                // = 窗口内容 =
                Box(modifier = Modifier.fillMaxSize().padding(top=48.dp).background(Color(0x0))) {

                    Column(Modifier.fillMaxSize()) {


                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(brush = backgroundBrush)
                        ) {
                            val targetWidth = when (selectedTab) {
                                PclTab.LAUNCH   -> 300.dp
                                PclTab.DOWNLOAD -> 170.dp
                                PclTab.SETTINGS -> 135.dp
                                PclTab.TOOLS    -> 120.dp
                            }

                            // 2. 宽度动画
                            val widthAnim = remember { Animatable(300.dp, Dp.VectorConverter) }
                            LaunchedEffect(targetWidth) {
                                widthAnim.animateTo(
                                    targetValue = targetWidth,
                                    animationSpec = tween(220, easing = EaseInOutExpo)
                                )
                            }

                            // 3. 内容区：left padding 跟动画宽度走，内容会"被侧边栏推着走"
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = widthAnim.value)   // ← 用动画值，不是 targetWidth
                            ) {
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        // 新页面从侧边栏后面滑出来（左→右），旧页面往右退场
                                        (slideInVertically { -it / 5 } + fadeIn(tween(120))) togetherWith
                                                (slideOutVertically { it / 5 } + fadeOut(tween(120)))
                                    },
                                    label = "page"
                                ) { tab ->
                                    when (tab) {
                                        PclTab.LAUNCH   -> LaunchPage()
                                        PclTab.DOWNLOAD -> DownloadPage()
                                        PclTab.SETTINGS -> SettingsPage()
                                        PclTab.TOOLS    -> ToolsPage()
                                    }
                                }
                            }

                            // 4. 侧边栏画在内容之上（覆盖内容左边缘，形成"从背后探出"的视觉）
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(widthAnim.value)
                                    .background(boxColor)
                            ) {
                                // sideBar content
                            }
                        }



                    }
                }

            }
        }
    }
}


@Composable
fun ToolsPage() {
    Box(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = {},
            text = "Button4",
            width = 100.dp,
            height = 60.dp,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun SettingsPage() {
    Box(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = {},
            text = "Button3",
            width = 100.dp,
            height = 60.dp,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun DownloadPage() {
    Box(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = {},
            text = "Button2",
            width = 100.dp,
            height = 60.dp,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun LaunchPage() {
    Box(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = {},
            text = "Button1",
            width = 100.dp,
            height = 60.dp,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}