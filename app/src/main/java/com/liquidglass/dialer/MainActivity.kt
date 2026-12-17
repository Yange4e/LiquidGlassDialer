package com.liquidglass.dialer

import android.app.role.RoleManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.liquidglass.dialer.data.Perms
import com.liquidglass.dialer.ui.DialerTheme
import com.liquidglass.dialer.ui.MainScreen
import com.liquidglass.dialer.ui.Onboarding

class MainActivity : ComponentActivity() {

    private val vm: DialerViewModel by viewModels()

    private var permsGranted by mutableStateOf(false)
    private var isDefault by mutableStateOf(false)
    private var dialNumber by mutableStateOf<String?>(null)

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshState()
        if (permsGranted) {
            vm.refresh()
            requestDialerRole(force = false)
        }
    }

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        refreshState()

        setContent {
            DialerTheme {
                Box(Modifier.fillMaxSize()) {
                    if (permsGranted) {
                        MainScreen(
                            vm = vm,
                            isDefault = isDefault,
                            onRequestDefault = { requestDialerRole(force = true) },
                            initialDial = dialNumber,
                            onDialConsumed = { dialNumber = null }
                        )
                    } else {
                        Onboarding(
                            onGrant = { permLauncher.launch(Perms.requestList()) },
                            onSettings = {
                                startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", packageName, null)
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
        if (permsGranted) vm.refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(i: Intent?) {
        val data = i?.data
        if (data != null && data.scheme == "tel") {
            dialNumber = Uri.decode(data.schemeSpecificPart)
        }
    }

    private fun refreshState() {
        permsGranted = Perms.coreGranted(this)
        val tm = getSystemService(TelecomManager::class.java)
        isDefault = tm.defaultDialerPackage == packageName
    }

    private fun requestDialerRole(force: Boolean) {
        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        if (!force && prefs.getBoolean("role_asked", false)) return
        val rm = getSystemService(RoleManager::class.java)
        if (rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
            prefs.edit().putBoolean("role_asked", true).apply()
            roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER))
        }
    }
}
