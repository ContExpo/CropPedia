package contexpo.croppedia.app.feature.ai

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import contexpo.croppedia.app.R
import contexpo.croppedia.app.core.ui.PlaceholderScreen

@Composable
fun AssistantScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(title = stringResource(R.string.screen_assistant_title), modifier = modifier)
}
