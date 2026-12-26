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