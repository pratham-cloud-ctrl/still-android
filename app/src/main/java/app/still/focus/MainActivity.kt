package app.still.focus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var requestedAction by mutableStateOf("")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedAction = intent?.action.orEmpty()
        setContent { StillApp(requestAction = requestedAction, onActionConsumed = {
            requestedAction = ""; intent.action = Intent.ACTION_MAIN
        }) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) { (application as StillApplication).repository.refresh() }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedAction = intent.action.orEmpty()
    }
    override fun onResume() {
        super.onResume()
        CheckInController.get(this).setMainForeground(true)
        CheckInController.get(this).refreshPermission()
        CheckInController.get(this).restoreIfEnabled()
    }
    override fun onPause() {
        CheckInController.get(this).setMainForeground(false)
        super.onPause()
    }
}
