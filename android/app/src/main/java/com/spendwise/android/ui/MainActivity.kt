package com.spendwise.android.ui

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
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

        val dao = (application as SpendWiseApp).database.transactions()
        repository = TransactionRepository(dao)
        val deviceId = getSharedPreferences("spendwise", MODE_PRIVATE).let { prefs ->
            prefs.getString("deviceId", null) ?: UUID.randomUUID().toString().also {
                prefs.edit().putString("deviceId", it).apply()
            }
        }
        syncClient = SyncClient(repository, deviceId)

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
        binding.statusText.text = buildString {
            append(if (listenerOn) "Notification access: on" else "Notification access: off")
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

    private fun syncNow() {
        lifecycleScope.launch {
            try {
                val message = syncClient.syncPending()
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
        return TextUtils.SimpleStringSplitter(':').also { it.setString(flat) }
            .asSequence()
            .any { ComponentName.unflattenFromString(it)?.packageName == cn.packageName }
    }
}
