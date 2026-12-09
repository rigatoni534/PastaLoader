package com.rigatoni534.pastaloader.modern

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.rigatoni534.pastaloader.core.Catalog
import com.rigatoni534.pastaloader.core.LoaderModel

/** Lets Compose watch the (plain Java) model: every change bumps [tick]. */
class ModelHolder(val model: LoaderModel) : LoaderModel.Listener {
    var tick by mutableIntStateOf(0)
        private set
    var message by mutableStateOf<String?>(null)
    var permissionIntent by mutableStateOf<Intent?>(null)

    override fun onChanged() { tick++ }
    override fun onMessage(message: String) { this.message = message }
    override fun onNeedInstallPermission(settings: Intent) { permissionIntent = settings }
}

class MainActivity : ComponentActivity() {
    private lateinit var holder: ModelHolder
    private var first = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        holder = ModelHolder(LoaderModel.get(this, Catalog.Tier.MODERN))
        val prefs = Prefs(this)
        setContent {
            PastaLoaderTheme(prefs) { HomeScreen(holder, prefs) }
        }
    }

    override fun onStart() {
        super.onStart()
        holder.model.addListener(holder)
        // First time: look for updates. After that, just notice what got installed meanwhile.
        if (first) { first = false; holder.model.refresh() } else holder.model.rescan()
    }

    override fun onStop() {
        holder.model.removeListener(holder)
        super.onStop()
    }
}
