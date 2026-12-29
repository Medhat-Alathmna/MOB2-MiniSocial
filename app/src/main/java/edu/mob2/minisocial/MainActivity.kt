package edu.mob2.minisocial

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.fragment.app.commitNow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import edu.mob2.minisocial.ui.auth.AuthFragment
import edu.mob2.minisocial.ui.auth.SessionViewModel
import edu.mob2.minisocial.ui.auth.Stage
import edu.mob2.minisocial.ui.tabs.TabsFragment
import kotlinx.coroutines.launch
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import edu.mob2.minisocial.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private val session by viewModels<SessionViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Never rehydrate a protected fragment tree after process death.
        super.onCreate(if (lastNonConfigurationInstance != null) savedInstanceState else null)
        enableEdgeToEdge()
        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val padding = insets.getInsets(WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            view.setPadding(padding.left, padding.top, padding.right, padding.bottom)
            insets
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                session.state.collect { gate ->
                    val ready = gate.stage == Stage.READY
                    val shown = supportFragmentManager.findFragmentById(R.id.container)
                    if ((ready && shown !is TabsFragment) || (!ready && shown !is AuthFragment)) {
                        supportFragmentManager.commitNow {
                            replace(R.id.container, if (ready) TabsFragment() else AuthFragment())
                        }
                    }
                    if (ready) session.consumeNotice()?.let { Toast.makeText(this@MainActivity, it, Toast.LENGTH_SHORT).show() }
                }
            }
        }
    }
}
