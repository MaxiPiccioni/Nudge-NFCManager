package com.nudge.tags

import android.app.KeyguardManager
import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.SideEffect
import com.nudge.tags.ui.NudgeApp

class MainActivity : ComponentActivity(), NfcAdapter.ReaderCallback {
    private val vm by viewModels<AppVm>()
    private var adapter: NfcAdapter? = null
    private var stoppedAt = 0L
    private var unlocking = false

    private val unlockLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        unlocking = false
        if (it.resultCode == RESULT_OK) { vm.locked = false; stoppedAt = 0L }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        adapter = NfcAdapter.getDefaultAdapter(this)
        setContent {
            // Con el bloqueo activo la app no aparece en recientes ni se puede capturar (hay contraseñas de chips).
            val secure = vm.lockEnabled
            SideEffect {
                if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            NudgeApp(
                vm,
                openNfcSettings = { startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) },
                unlock = ::askUnlock,
                // shortcut: se comparte como texto; para adjuntar un .csv real usar FileProvider.
                share = { text ->
                    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Exportar inventario"))
                },
            )
        }
    }

    /** Usa el PIN/patrón/huella del celular. shortcut: API de Keyguard (obsoleta pero sin dependencias); migrar a BiometricPrompt si hace falta UI propia. */
    private fun askUnlock() {
        if (unlocking) return
        val km = getSystemService(KeyguardManager::class.java)
        @Suppress("DEPRECATION")
        val intent = if (km.isDeviceSecure) km.createConfirmDeviceCredentialIntent("Nudge Tags", "Confirmá que sos vos para abrir la app.") else null
        if (intent == null) { vm.locked = false; return }
        unlocking = true
        unlockLauncher.launch(intent)
    }

    override fun onStop() {
        super.onStop()
        if (!unlocking) stoppedAt = SystemClock.elapsedRealtime()
    }

    override fun onResume() {
        super.onResume()
        val a = adapter
        vm.nfcState = when {
            a == null -> NfcState.Absent
            !a.isEnabled -> NfcState.Off
            else -> NfcState.On
        }
        vm.deviceSecure = getSystemService(KeyguardManager::class.java).isDeviceSecure
        if (vm.lockEnabled && !vm.deviceSecure) vm.setLock(false) // sin bloqueo de pantalla no hay con qué verificar
        if (!vm.lockEnabled) vm.locked = false
        else if (!unlocking && stoppedAt != 0L && SystemClock.elapsedRealtime() - stoppedAt > 30_000) vm.locked = true
        if (vm.locked) askUnlock()
        // Reader mode: el chip llega a la app sin que Android abra su enlace por su cuenta.
        if (a != null && a.isEnabled) {
            a.enableReaderMode(
                this, this,
                NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V,
                null,
            )
        }
    }

    override fun onPause() {
        super.onPause()
        adapter?.disableReaderMode(this)
    }

    override fun onTagDiscovered(tag: Tag) = vm.onTag(tag)
}
