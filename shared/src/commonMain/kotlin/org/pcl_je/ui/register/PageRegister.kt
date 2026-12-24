package org.pcl_je.ui.register

import androidx.compose.runtime.Composable

class PageRegister {
    companion object {
        val pages: HashMap<String, @Composable () -> Unit> = hashMapOf()

        fun registerPage(id: String, content: @Composable () -> Unit) {
            if (!pages.containsKey(id)) {
                pages[id] = content
            } else {
                throw RegisterConflictError("Page $id is already registered!")
            }
        }
    }
}