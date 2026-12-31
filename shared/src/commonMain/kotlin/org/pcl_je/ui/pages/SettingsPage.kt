package org.pcl_je.ui.pages

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.ui.components.Button
import org.pcl_je.ui.components.CollapsibleRippleBox
import org.pcl_je.ui.components.ControlTypeLabel
import org.pcl_je.ui.components.PclCheckBox
import org.pcl_je.ui.components.PclControlPalette
import org.pcl_je.ui.components.PclDate
import org.pcl_je.ui.components.PclDatePicker
import org.pcl_je.ui.components.PclDialog
import org.pcl_je.ui.components.PclDropdown
import org.pcl_je.ui.components.PclProgressBar
import org.pcl_je.ui.components.PclRadioGroup
import org.pcl_je.ui.components.PclSlider
import org.pcl_je.ui.components.PclSwitch
import org.pcl_je.ui.components.PclTextField
import org.pcl_je.ui.components.PclTime
import org.pcl_je.ui.components.PclTimePicker
import org.pcl_je.ui.components.RippleBox
import org.pcl_je.ui.components.RippleListItem
import org.pcl_je.ui.components.ScrollBox
import org.pcl_je.ui.components.SimpleListItem
import org.pcl_je.ui.functions.lighten
import org.pcl_je.ui.theme.longMaoBlue
import org.pcl_je.ui.theme.longMaoGray

private val logger: Logger = LogManager.getLogger("Core")

private var select by mutableStateOf("test1")

/** 弹窗状态提升到窗口根层级，使遮罩可以覆盖侧边栏。 */
internal var settingsDialogVisible by mutableStateOf(false)

@Composable
fun SettingsPage() {
    logger.trace("SettingsPage composing, selected={}", select)
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = select,
            transitionSpec = {
                (slideInVertically { -it / 7 } + fadeIn(tween(120))) togetherWith
                        (slideOutVertically { it / 7 } + fadeOut(tween(120)))
            },
            label = "page"
        ) { select ->
            when (select) {
                "test1" -> test1()
                "test2" -> test2()
            }
        }
    }
}

@Composable
fun test1() {
    logger.trace("SettingsPage showcase page composing: test1")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 10.dp)
        ,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RippleBox(
            modifier = Modifier
                .padding(10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(longMaoGray)
                .fillMaxWidth()
                .height(300.dp),
            onClick = { logger.debug("SettingsPage test1 card clicked: card-1") },
            shape = RoundedCornerShape(10.dp),
            hoverColor = longMaoBlue.copy(alpha = 0.08f),
            borderHoverColor = longMaoBlue.lighten(0.05f),
            disableClickAnimation = true
        ) {

        }


        RippleBox(
            modifier = Modifier
                .padding(10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(longMaoGray)
                .fillMaxWidth()
                .height(300.dp),
            onClick = { logger.debug("SettingsPage test1 card clicked: card-2") },
            shape = RoundedCornerShape(10.dp),
            hoverColor = longMaoBlue.copy(alpha = 0.08f),
            borderHoverColor = longMaoBlue.lighten(0.05f),
            disableClickAnimation = true
        ) {

        }
    }

}

@Composable
fun test2() {
    logger.trace("SettingsPage showcase page composing: test2")
    var inputText by remember { mutableStateOf("Toeddesert1170") }
    var checked by remember { mutableStateOf(true) }
    var switched by remember { mutableStateOf(true) }
    var radioOption by remember { mutableStateOf("标准") }
    var sliderValue by remember { mutableStateOf(65f) }
    var dropdownValue by remember { mutableStateOf("原版") }
    var dateValue by remember { mutableStateOf(PclDate(2026, 12, 23)) }
    var timeValue by remember { mutableStateOf(PclTime(15, 30)) }
    var progress by remember { mutableStateOf(0.65f) }
    var collapsibleExpanded by remember { mutableStateOf(true) }
    var collapsedSelected by remember { mutableStateOf(0) }
    var scrollSelected by remember { mutableStateOf(0) }
    val versionItems = remember {
        listOf(
            "26.1-s" to "26.1  Fabric 0.18.5",
            "1.21 Sky isn't Limit" to "1.21.8  Fabric 0.19.3",
            "BMTNII" to "1.21.1  NeoForge 21.1.268",
            "鞘翅飞机" to "1.20.1  Fabric 0.16.14",
            "1.21.4" to "1.21.4  Fabric 0.16.10",
            "1.20.6" to "1.20.6  NeoForge 21.0.167",
            "1.19.4" to "1.19.4  Forge 45.4.0"
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ShowcaseCard(title = "文本框") {
                        PclTextField(
                            value = inputText,
                            onValueChange = {
                                logger.debug("SettingsPage text field changed: {}", it)
                                inputText = it
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = "玩家名称",
                            placeholder = "请输入玩家名称"
                        )
                        ControlTypeLabel("当前输入：$inputText")
                    }

                    ShowcaseCard(title = "选择控件") {
                        ControlTypeLabel("复选框")
                        PclCheckBox(
                            checked = checked,
                            onCheckedChange = {
                                logger.debug("SettingsPage checkbox toggled: {}", it)
                                checked = it
                            },
                            text = "启用自定义控件样式"
                        )
                        ControlTypeLabel("开关")
                        PclSwitch(
                            checked = switched,
                            onCheckedChange = {
                                logger.debug("SettingsPage switch toggled: {}", it)
                                switched = it
                            },
                            text = "自动检查更新"
                        )
                        ControlTypeLabel("单选框")
                        PclRadioGroup(
                            options = listOf("标准", "精简", "详细"),
                            selected = radioOption,
                            onSelectedChange = {
                                logger.debug("SettingsPage radio group changed: {}", it)
                                radioOption = it
                            },
                            horizontal = true
                        )
                    }

                    ShowcaseCard(title = "下拉框") {
                        ControlTypeLabel("当前选择：$dropdownValue")
                        PclDropdown(
                            selected = dropdownValue,
                            options = listOf("原版", "快照版", "离线版"),
                            onSelectedChange = {
                                logger.debug("SettingsPage dropdown changed: {}", it)
                                dropdownValue = it
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = "请选择版本"
                        )
                    }

                    ShowcaseCard(title = "可折叠容器") {
                        ControlTypeLabel("点击标题栏切换展开 / 折叠")
                        CollapsibleRippleBox(
                            title = "收藏夹 (${versionItems.take(4).size})",
                            modifier = Modifier.fillMaxWidth(),
                            initiallyExpanded = true,
                            onExpandedChange = {
                                logger.debug("SettingsPage collapsible changed: {}", it)
                                collapsibleExpanded = it
                            }
                        ) {
                            versionItems.take(4).forEachIndexed { index, [title, subtitle] ->
                                RippleListItem(
                                    title = title,
                                    subtitle = subtitle,
                                    selected = collapsedSelected == index,
                                    onClick = {
                                        logger.debug("SettingsPage collapsible item clicked: {}", title)
                                        collapsedSelected = index
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    leading = { ShowcaseVersionIcon() }
                                )
                            }
                        }
                        ControlTypeLabel(
                            "当前状态：${if (collapsibleExpanded) "展开" else "折叠"}，选中：${versionItems[collapsedSelected].first}"
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ShowcaseCard(title = "滑块") {
                        ControlTypeLabel("数值：${sliderValue.toInt()}")
                        PclSlider(
                            value = sliderValue,
                            onValueChange = {
                                logger.debug("SettingsPage slider changed: {}", it)
                                sliderValue = it
                            },
                            modifier = Modifier.fillMaxWidth(),
                            valueRange = 0f..100f,
                            steps = 9,
                            showValue = true,
                            valueText = { "${it.toInt()}" }
                        )
                        PclSlider(
                            value = progress,
                            onValueChange = {
                                logger.debug("SettingsPage progress slider changed: {}", it)
                                progress = it
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    ShowcaseCard(title = "日期与时间") {
                        ControlTypeLabel("日期")
                        PclDatePicker(
                            value = dateValue,
                            onValueChange = {
                                logger.debug("SettingsPage date changed: {}", it)
                                dateValue = it
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        ControlTypeLabel("时间")
                        PclTimePicker(
                            value = timeValue,
                            onValueChange = {
                                logger.debug("SettingsPage time changed: {}", it)
                                timeValue = it
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    ShowcaseCard(title = "滚动容器") {
                        ControlTypeLabel("自定义滚动条 · 滚轮 / 悬停 / 拖拽")
                        ScrollBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(176.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PclControlPalette.field)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                versionItems.forEachIndexed { index, [title, subtitle] ->
                                    RippleListItem(
                                        title = title,
                                        subtitle = subtitle,
                                        selected = scrollSelected == index,
                                        onClick = {
                                            logger.debug("SettingsPage scroll item clicked: {}", title)
                                            scrollSelected = index
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        leading = { ShowcaseVersionIcon() }
                                    )
                                }
                            }
                        }
                        ControlTypeLabel("滚动选中：${versionItems[scrollSelected].first}")
                    }

                    ShowcaseCard(title = "进度条") {
                        ControlTypeLabel("确定进度：${(progress * 100).toInt()}%")
                        PclProgressBar(
                            progress = progress,
                            modifier = Modifier.fillMaxWidth(),
                            height = 8.dp,
                            showLabel = true
                        )
                        ControlTypeLabel("不确定进度")
                        PclProgressBar(
                            progress = 0f,
                            modifier = Modifier.fillMaxWidth(),
                            indeterminate = true
                        )
                    }

                    ShowcaseCard(title = "弹窗") {
                        Text(
                            text = "点击按钮在当前页面内打开模态弹窗，遮罩只覆盖设置页内容区域。",
                            color = PclControlPalette.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Button(
                            onClick = {
                                logger.debug("SettingsPage open dialog button clicked")
                                settingsDialogVisible = true
                            },
                            width = 132.dp,
                            height = 36.dp,
                            text = "打开内嵌弹窗",
                            textColor = Color.White,
                            backgroundColor = PclControlPalette.accent,
                            hoverColor = PclControlPalette.accent.copy(alpha = 0.86f),
                            pressColor = PclControlPalette.accent.copy(alpha = 0.72f),
                            borderColor = PclControlPalette.accent,
                            borderHoverColor = PclControlPalette.accent
                        )
                    }
                }
            }
        }

    }
}

/**
 * 设置在窗口根节点上的弹窗宿主。
 *
 * 放在 Main 的根 Box 中，使弹窗和遮罩能够盖住侧边栏与标题栏。
 */
@Composable
fun SettingsDialogHost() {
    logger.trace("SettingsDialogHost composing, visible={}", settingsDialogVisible)
    PclDialog(
        visible = settingsDialogVisible,
        onDismissRequest = {
            logger.debug("SettingsPage dialog dismissed")
            settingsDialogVisible = false
        },
        title = "PCL 内嵌弹窗",
        content = {
            DialogBullet("这是一个嵌入当前界面的模态弹窗，不是新的系统窗口。")
            DialogBullet("背景遮罩覆盖整个窗口内容区域，包括侧边栏和标题栏。")
            DialogBullet("下拉框、日期与时间面板同样在当前窗口内部弹出。")
        },
        buttons = {
            Button(
                onClick = {
                    logger.debug("SettingsPage dialog cancel clicked")
                    settingsDialogVisible = false
                },
                width = 88.dp,
                height = 34.dp,
                text = "取消",
                textColor = PclControlPalette.textSecondary,
                backgroundColor = Color.Transparent,
                hoverColor = Color.White.copy(alpha = 0.08f),
                pressColor = Color.White.copy(alpha = 0.14f),
                borderColor = PclControlPalette.borderHover,
                borderHoverColor = Color.White.copy(alpha = 0.46f)
            )
            Button(
                onClick = {
                    logger.debug("SettingsPage dialog confirm clicked")
                    settingsDialogVisible = false
                },
                width = 88.dp,
                height = 34.dp,
                text = "确定",
                textColor = Color.White,
                hoverColor = PclControlPalette.accent.copy(alpha = 0.5f),
                pressColor = PclControlPalette.accent.copy(alpha = 0.1f),
                borderColor = PclControlPalette.accent,
                borderHoverColor = PclControlPalette.accent
            )
        }
    )
}

@Composable
private fun ShowcaseVersionIcon() {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(PclControlPalette.accent.copy(alpha = 0.35f))
    )
}

@Composable
private fun ShowcaseCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    logger.trace("ShowcaseCard composing, title={}", title)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(longMaoGray)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 20.sp
        )
        content()
    }
}

@Composable
private fun DialogBullet(text: String) {
    logger.trace("DialogBullet composing, text={}", text)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "·",
            color = Color.White,
            fontSize = 13.sp,
            lineHeight = 20.sp
        )
        Text(
            text = text,
            color = Color.White,
            fontSize = 13.sp,
            lineHeight = 20.sp
        )
    }
}

class ItemIndex(text: String, action: () -> Unit) {
    init {
        logger.trace("ItemIndex created, text={}", text)
    }

    var text_ = text
    var action_: () -> Unit = action
}

@Composable
fun SettingsPageSideBar() {
    logger.trace("SettingsPageSideBar composing")
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {

            val list: ArrayList<ItemIndex> = arrayListOf()

            list.add(ItemIndex("test1", {
                logger.debug("SettingsPage sidebar item clicked: test1")
                select="test1"
            }))
            list.add(ItemIndex("test2", {
                logger.debug("SettingsPage sidebar item clicked: test2")
                select="test2"
            }))

            for (i in list) {
                SimpleListItem(i.action_, i.text_, selected = (select == i.text_))
            }

        }
    }
}