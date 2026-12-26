package com.focusshield.app

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var toggleBtn: Button
    private lateinit var pinInput: EditText
    private lateinit var savePinBtn: Button
    private lateinit var domainInput: EditText
    private lateinit var addDomainBtn: Button
    private lateinit var blocklistText: TextView

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startService(Intent(this, FocusVpnService::class.java))
            updateStatus(true)
        } else {
            Toast.makeText(this, "VPN permission is required to block sites", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        toggleBtn = findViewById(R.id.toggleBtn)
        pinInput = findViewById(R.id.pinInput)
        savePinBtn = findViewById(R.id.savePinBtn)
        domainInput = findViewById(R.id.domainInput)
        addDomainBtn = findViewById(R.id.addDomainBtn)
        blocklistText = findViewById(R.id.blocklistText)

        updateStatus(ShieldPrefs.isActive(this))
        renderBlocklist()

        toggleBtn.setOnClickListener {
            val active = ShieldPrefs.isActive(this)
            if (active) {
                if (!checkPinAllowed()) return@setOnClickListener
                val stopIntent = Intent(this, FocusVpnService::class.java).apply {
                    action = FocusVpnService.ACTION_STOP
                }
                startService(stopIntent)
                updateStatus(false)
            } else {
                val prepare = VpnService.prepare(this)
                if (prepare != null) {
                    vpnPermissionLauncher.launch(prepare)
                } else {
                    startService(Intent(this, FocusVpnService::class.java))
                    updateStatus(true)
                }
            }
        }

        savePinBtn.setOnClickListener {
            val entered = pinInput.text.toString().trim()
            if (entered.length < 4) {
                Toast.makeText(this, "Use at least 4 digits", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val currentPin = ShieldPrefs.getPin(this)
            if (currentPin.isEmpty()) {
                ShieldPrefs.setPin(this, entered)
                Toast.makeText(this, "PIN saved", Toast.LENGTH_SHORT).show()
                pinInput.text.clear()
            } else if (entered == currentPin) {
                Toast.makeText(this, "PIN verified", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Wrong PIN", Toast.LENGTH_SHORT).show()
            }
        }

        addDomainBtn.setOnClickListener {
            val raw = domainInput.text.toString()
                .trim()
                .lowercase()
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .substringBefore("/")

            if (raw.isEmpty() || !raw.contains(".")) {
                Toast.makeText(this, "Enter a valid domain like example.com", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val list = ShieldPrefs.getBlockedDomains(this)
            list.add(raw)
            ShieldPrefs.saveBlockedDomains(this, list)
            domainInput.text.clear()
            renderBlocklist()
            Toast.makeText(this, "Blocked $raw", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkPinAllowed(): Boolean {
        val currentPin = ShieldPrefs.getPin(this)
        if (currentPin.isEmpty()) return true
        val entered = pinInput.text.toString().trim()
        return if (entered == currentPin) {
            true
        } else {
            Toast.makeText(this, "Enter your PIN first to turn Shield OFF", Toast.LENGTH_SHORT).show()
            false
        }
    }

    private fun updateStatus(active: Boolean) {
        statusText.text = if (active) "Shield status: ON (protecting phone)" else "Shield status: OFF"
        toggleBtn.text = if (active) "Turn Shield OFF (PIN required)" else "Turn Shield ON (VPN)"
    }

    private fun renderBlocklist() {
        val domains = ShieldPrefs.getBlockedDomains(this).sorted()
        blocklistText.text = domains.joinToString("
") { "• $it" }
    }
}
