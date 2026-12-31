package app.str4tus.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import app.str4tus.Graph
import app.str4tus.api.QuestionItem
import app.str4tus.api.QuestionReq
import app.str4tus.data.Devices
import app.str4tus.data.I18n
import app.str4tus.data.Prefs
import app.str4tus.runtime.RuntimePaths
import app.str4tus.ui.screens.QuestionPanel
import app.str4tus.ui.theme.OcTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class QuestionPanelTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val question = QuestionReq(
        id = "q1",
        sessionID = "s1",
        questions = listOf(
            QuestionItem(question = "First question", header = "", options = emptyList(), multiple = false, custom = true),
            QuestionItem(question = "Second question", header = "", options = emptyList(), multiple = false, custom = true),
        ),
    )

    @Before fun wire() {
        val a = compose.activity.application
        a.applicationInfo.nativeLibraryDir = a.filesDir.absolutePath
        Graph.app = a
        Graph.prefs = Prefs(a).apply { colorMode = "dark" }
        Graph.paths = RuntimePaths(a)
        Graph.devices = Devices(Graph.prefs)
        I18n.lang = "en"
    }

    @After fun back() { I18n.lang = "system" }

    private fun typeAndPressEnter(text: String) {
        compose.onNode(hasSetTextAction()).performClick()
        compose.onNode(hasSetTextAction()).performTextInput(text)
        compose.onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
    }

    @Test fun alwaysModeSendsOnEnter() {
        Graph.prefs.enterKeyModeValue = "always"
        compose.setContent { OcTheme { QuestionPanel(question, null) } }
        compose.waitForIdle()
        typeAndPressEnter("hello")
        compose.onNodeWithText("Second question").assertExists()
    }

    @Test fun neverModeDoesNotSendOnEnter() {
        Graph.prefs.enterKeyModeValue = "never"
        compose.setContent { OcTheme { QuestionPanel(question, null) } }
        compose.waitForIdle()
        typeAndPressEnter("hello")
        compose.onNodeWithText("Second question").assertDoesNotExist()
    }
}
