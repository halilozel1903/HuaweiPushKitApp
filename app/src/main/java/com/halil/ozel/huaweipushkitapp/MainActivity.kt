package com.halil.ozel.huaweipushkitapp

import android.Manifest
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.halil.ozel.huaweipushkitapp.databinding.ActivityMainBinding
import com.huawei.agconnect.AGConnectOptionsBuilder
import com.huawei.hms.aaid.HmsInstanceId
import com.huawei.hms.common.ApiException
import com.huawei.hms.push.HmsMessaging
import java.text.DateFormat
import java.util.Date
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {
    private lateinit var store: PushStore
    private lateinit var binding: ActivityMainBinding

    private val storeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == PushStore.KEY_TOKEN || key == PushStore.KEY_MESSAGES) {
            runOnUiThread { showStoredState() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.updatePadding(left = bars.left, right = bars.right, bottom = bars.bottom)
            insets
        }
        store = PushStore(this)
        binding.refreshToken.setOnClickListener { refreshToken() }
        binding.deleteToken.setOnClickListener { deleteToken() }
        binding.subscribeTopic.setOnClickListener { changeTopic(subscribe = true) }
        binding.unsubscribeTopic.setOnClickListener { changeTopic(subscribe = false) }
        binding.turnOnPush.setOnClickListener { setPushEnabled(true) }
        binding.turnOffPush.setOnClickListener { setPushEnabled(false) }
        binding.clearMessages.setOnClickListener {
            store.clearMessages()
            binding.statusText.setText(R.string.status_log_cleared)
        }
        showStoredState()
        requestNotificationPermission()
    }

    override fun onStart() {
        super.onStart()
        store.listen(storeListener)
        showStoredState()
    }

    override fun onStop() {
        store.unlisten(storeListener)
        super.onStop()
    }

    private fun showStoredState() {
        showToken()
        showMessages()
    }

    private fun showToken() {
        val token = store.token()
        binding.tokenValue.text = if (token.isEmpty()) getString(R.string.token_empty) else token
    }

    private fun showMessages() {
        val messages = store.messages()
        if (messages.isEmpty()) {
            binding.messageLog.setText(R.string.messages_empty)
            return
        }
        val format = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM)
        binding.messageLog.text = messages.joinToString(separator = "\n\n") { message ->
            val whenText = format.format(Date(message.atMillis))
            val title = message.title.ifEmpty { getString(R.string.message_untitled) }
            val body = message.body.ifEmpty { getString(R.string.message_no_body) }
            getString(
                R.string.message_entry,
                whenText,
                message.kind,
                message.channelId,
                title,
                body,
            )
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) {
            return
        }
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            REQUEST_NOTIFICATIONS,
        )
    }

    private fun refreshToken() = runTokenRequest { appId ->
        val token = HmsInstanceId.getInstance(this).getToken(appId, HCM)
        if (token.isNullOrEmpty()) {
            // Older versions of HMS Core deliver it to HuaweiPushService.onNewToken instead.
            R.string.status_token_pending
        } else {
            store.saveToken(token)
            R.string.status_token_ready
        }
    }

    private fun deleteToken() = runTokenRequest { appId ->
        HmsInstanceId.getInstance(this).deleteToken(appId, HCM)
        store.clearToken()
        R.string.status_token_deleted
    }

    /** Push Kit answers token requests only outside the main thread. [request] returns the text for the status line. */
    private fun runTokenRequest(request: (appId: String) -> Int) {
        val appId = AGConnectOptionsBuilder().build(this).getString(APP_ID)
        if (appId.isNullOrEmpty()) {
            binding.statusText.setText(R.string.status_no_project)
            return
        }
        binding.statusText.setText(R.string.status_working)
        thread {
            val status = try {
                getString(request(appId))
            } catch (error: ApiException) {
                getString(R.string.status_token_failed, error.message)
            }
            runOnUiThread { binding.statusText.text = status }
        }
    }

    private fun changeTopic(subscribe: Boolean) {
        val topic = binding.topicInput.text.toString().trim()
        if (!TOPIC.matches(topic)) {
            binding.statusText.setText(R.string.status_topic_invalid)
            return
        }
        val task = if (subscribe) {
            HmsMessaging.getInstance(this).subscribe(topic)
        } else {
            HmsMessaging.getInstance(this).unsubscribe(topic)
        }
        task.addOnCompleteListener { completed ->
            if (completed.isSuccessful) {
                binding.statusText.text = getString(
                    if (subscribe) R.string.status_subscribed else R.string.status_unsubscribed,
                    topic,
                )
            } else {
                binding.statusText.text = getString(
                    R.string.status_topic_failed,
                    completed.exception?.message ?: "",
                )
            }
        }
    }

    private fun setPushEnabled(enabled: Boolean) {
        val task = if (enabled) {
            HmsMessaging.getInstance(this).turnOnPush()
        } else {
            HmsMessaging.getInstance(this).turnOffPush()
        }
        task.addOnCompleteListener { completed ->
            if (completed.isSuccessful) {
                binding.statusText.setText(if (enabled) R.string.status_push_on else R.string.status_push_off)
            } else {
                binding.statusText.text = getString(
                    R.string.status_push_failed,
                    completed.exception?.message ?: "",
                )
            }
        }
    }

    companion object {
        private const val HCM = "HCM"
        private const val APP_ID = "client/app_id"
        private const val REQUEST_NOTIFICATIONS = 100
        private val TOPIC = Regex("[a-zA-Z0-9\\-_.~%]{1,900}")
    }
}
