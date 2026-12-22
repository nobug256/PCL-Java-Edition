package org.pcl_je.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.pcl_je.ui.theme.longMaoBlue

@Composable
fun SimpleListItem(onClick: () -> Unit, text: String) {
    Button(onClick = onClick, text = text, width = 130.dp, height = 30.dp, modifier = Modifier.padding(vertical = 5.dp).fillMaxWidth(), borderColor = Color(0), hoverColor = longMaoBlue.copy(alpha = 0.3f), hoverExpandMillis = 80, shape = RoundedCornerShape(bottomEnd = 5.dp, topEnd = 5.dp))
}
