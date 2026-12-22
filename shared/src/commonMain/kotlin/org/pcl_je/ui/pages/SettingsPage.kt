package org.pcl_je.ui.pages

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.pcl_je.ui.components.Button
import org.pcl_je.ui.components.SimpleListItem
import org.pcl_je.ui.theme.longMaoBlue
import javax.swing.JDialog
import kotlin.ranges.rangeTo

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

fun test() {

}

@Composable
fun SettingsPageSideBar() {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {

            val list: HashMap<()->Unit, String> = HashMap()

            list[{
               println("test1")
            }] = "Test1"

            for (i in list.keys ) {
                SimpleListItem(i, "${list[i]}")
            }

        }
    }
}