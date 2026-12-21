import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.maniramezan.kmpcomponents.KmpTheme
import io.github.maniramezan.kmpcomponents.ScrollableForm

// Every public inline function of the library belongs here, called with defaults and with arguments.
@Composable
fun DefaultForm() {
    KmpTheme {
        ScrollableForm { Text("Name") }
    }
}

@Composable
fun ArgumentForm(skip: Boolean) {
    KmpTheme {
        ScrollableForm(contentPadding = PaddingValues()) {
            // A non-local return, which only compiles when the function is really inlined.
            if (skip) return@KmpTheme
            Text("Name")
        }
    }
}
