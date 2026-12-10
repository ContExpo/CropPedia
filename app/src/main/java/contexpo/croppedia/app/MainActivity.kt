package contexpo.croppedia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import contexpo.croppedia.app.core.navigation.CropPediaRoot
import contexpo.croppedia.app.core.ui.theme.CropPediaTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CropPediaTheme {
                CropPediaRoot()
            }
        }
    }
}
