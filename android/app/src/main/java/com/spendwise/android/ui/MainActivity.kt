package com.spendwise.android.ui

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.spendwise.android.SpendWiseApp
import com.spendwise.android.data.TransactionRepository
import com.spendwise.android.databinding.ActivityMainBinding
import com.spendwise.android.sync.SyncClient
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repository: TransactionRepository
    private lateinit var syncClient: SyncClient
    private lateinit var prefs: android.content.SharedPreferences

    private val smsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val ok = granted.values.any { it }
        binding.statusText.text = if (ok) "SMS permission granted" else "SMS permission denied"
        refreshPending()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("spendwise", MODE_PRIVATE)
        val dao = (application as SpendWiseApp).database.transactions()
        repository = TransactionRepository(dao)
        val deviceId = prefs.getString("deviceId", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("deviceId", it).apply()
        }
        syncClient = SyncClient(repository, deviceId)

        binding.inputServerUrl.setText(prefs.getString("serverUrl", "http://10.0.2.2:8088"))
        binding.inputUsername.setText(prefs.getString("username", "admin"))

        binding.btnLogin.setOnClickListener { login() }
        binding.btnNotificationAccess.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        binding.btnSmsPermission.setOnClickListener {
            smsPermissionLauncher.launch(
                arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
            )
        }
        binding.btnSync.setOnClickListener { syncNow() }
    }

    override fun onResume() {
        super.onResume()
        refreshPending()
        val listenerOn = isNotificationServiceEnabled()
        val smsOn = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) ==
            PackageManager.PERMISSION_GRANTED
        val loggedIn = !prefs.getString("token", null).isNullOrBlank()
        binding.statusText.text = buildString {
            append(if (loggedIn) "Signed in" else "Not signed in")
            append(" · ")
            append(if (listenerOn) "Notifications: on" else "Notifications: off")
            append(" · ")
            append(if (smsOn) "SMS: on" else "SMS: off")
        }
    }

    private fun refreshPending() {
        lifecycleScope.launch {
            val count = repository.pendingCount()
            binding.pendingCount.text = getString(com.spendwise.android.R.string.pending_count, count)
        }
    }

    private fun login() {
        val serverUrl = binding.inputServerUrl.text?.toString()?.trim().orEmpty()
        val username = binding.inputUsername.text?.toString()?.trim().orEmpty()
        val password = binding.inputPassword.text?.toString().orEmpty()
        if (serverUrl.isBlank() || username.isBlank() || password.isBlank()) {
            Toast.makeText(this, "Enter server URL, username, and password", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val token = syncClient.login(serverUrl, username, password)
                prefs.edit()
                    .putString("serverUrl", serverUrl)
                    .putString("username", username)
                    .putString("token", token)
                    .apply()
                binding.statusText.text = "Signed in"
                Toast.makeText(this@MainActivity, "Signed in", Toast.LENGTH_SHORT).show()
            } catch (ex: Exception) {
                Toast.makeText(this@MainActivity, ex.message ?: "Login failed", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun syncNow() {
        val serverUrl = binding.inputServerUrl.text?.toString()?.trim()
            ?: prefs.getString("serverUrl", null)
        val token = prefs.getString("token", null)
        if (serverUrl.isNullOrBlank() || token.isNullOrBlank()) {
            Toast.makeText(this, "Sign in first", Toast.LENGTH_SHORT).show()
            return
        }

        prefs.edit().putString("serverUrl", serverUrl).apply()

        lifecycleScope.launch {
            try {
                val message = syncClient.syncPending(serverUrl, token)
                binding.statusText.text = message
                refreshPending()
            } catch (ex: Exception) {
                Toast.makeText(this@MainActivity, ex.message ?: "Sync failed", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun isNotificationServiceEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        if (flat.isNullOrEmpty()) return false
        val cn = ComponentName(this, com.spendwise.android.service.UpiNotificationListener::class.java)
        return flat.split(':').any { part ->
            ComponentName.unflattenFromString(part)?.packageName == cn.packageName
        }
    }
}
