package org.sorokina.project

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.extensions.compose.lifecycle.LifecycleController
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import io.github.vinceglb.filekit.FileKit
import org.sorokina.project.component.RootComponentImpl
import javax.swing.SwingUtilities

fun main() {
    java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ru-RU"))
    FileKit.init(appId = "org.sorokina.project.schedule")
    val lifecycle = LifecycleRegistry()
    lateinit var root: RootComponentImpl
    SwingUtilities.invokeAndWait {
        root = RootComponentImpl(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
        )
    }

    application {
        val windowState = rememberWindowState()
        LifecycleController(lifecycle, windowState)
        Window(
            state = windowState,
            onCloseRequest = ::exitApplication,
            title = "Расписание ВГТУ"
        ) {
            App(root)
        }
    }
}
