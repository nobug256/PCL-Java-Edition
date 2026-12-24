package org.pcl_je.ui.register

import androidx.compose.runtime.Composable
import javax.swing.text.TabableView

class Tab(var page_id : String, val content: @Composable () -> Unit) {
}

class TabRegister {

    companion object {
        val tabs: HashMap<String, Tab> = hashMapOf()

        fun registerPage(id: String,  tab: Tab) {
            if (!tabs.containsKey(id)) {
                tabs[id] = tab
            } else {

            }
        }
    }
}