package com.liquidglass.dialer.incall

import android.content.Intent
import android.os.Bundle
import android.telecom.Call
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.liquidglass.dialer.ui.DialerTheme

class InCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // экран звонка поверх блокировки + включение экрана
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            DialerTheme {
                InCallScreen(onFinish = { finish() })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(i: Intent?) {
        if (i?.getBooleanExtra(CallNotifier.EXTRA_ANSWER, false) == true) {
            val info = CallManager.primaryNow()
            if (info != null && info.state == Call.STATE_RINGING) CallManager.answer(info)
            i.removeExtra(CallNotifier.EXTRA_ANSWER)
        }
    }
}
