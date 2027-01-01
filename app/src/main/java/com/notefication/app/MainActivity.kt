package com.notefication.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var editReminder: EditText
    private lateinit var persistentSwitch: Switch
    private var editingId: Long? = null
    private var pendingText: String? = null
    private var pendingId: Long? = null
    private var pendingPersistent = true
    private var waitingForSettings = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureTransparentWindow()
        setContentView(R.layout.activity_main)

        editReminder = findViewById(R.id.edit_reminder)
        persistentSwitch = findViewById(R.id.switch_persistent)
        val root = findViewById<View>(R.id.root)
        val saveButton = findViewById<Button>(R.id.button_save)

        root.setOnClickListener { finish() }
        saveButton.setOnClickListener { saveReminder() }
        editReminder.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                saveReminder()
                true
            } else {
                false
            }
        }

        ReminderStore.migrateLegacy(this)
        loadFromIntent(intent)
        applyInsets(root)
        editReminder.requestFocus()
        showKeyboard()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        loadFromIntent(intent)
        editReminder.requestFocus()
        showKeyboard()
    }

    override fun onResume() {
        super.onResume()
        if (!waitingForSettings) return

        waitingForSettings = false
        val text = pendingText
        val id = pendingId
        val persistent = pendingPersistent
        pendingText = null
        pendingId = null
        if (text != null && ReminderNotifications.canPost(this)) {
            completeSave(text, id, persistent)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_NOTIFICATIONS) return

        val text = pendingText
        val id = pendingId
        val persistent = pendingPersistent
        pendingText = null
        pendingId = null
        val granted = grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED

        if (granted && text != null) {
            completeSave(text, id, persistent)
            return
        }

        editReminder.error = getString(R.string.error_permission)
        Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show()

        val cannotAskAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        if (cannotAskAgain) {
            showNotificationSettingsDialog(text, id, persistent)
        }
    }

    /** Abre o lembrete da notificação para editar, ou uma caixa vazia para criar um novo. */
    private fun loadFromIntent(intent: Intent?) {
        val id = intent?.getLongExtra(EXTRA_REMINDER_ID, -1L) ?: -1L
        val reminder = if (id > 0) ReminderStore.get(this, id) else null

        editingId = reminder?.id
        editReminder.setText(reminder?.text ?: "")
        editReminder.setSelection(editReminder.text.length)
        editReminder.error = null
        // Lembrete novo já vem fixo; ao editar, mostra o que está salvo.
        persistentSwitch.isChecked = reminder?.persistent ?: true
    }

    private fun saveReminder() {
        val text = editReminder.text.toString().trim()
        val persistent = persistentSwitch.isChecked

        if (text.isEmpty()) {
            editReminder.error = getString(R.string.error_empty)
            return
        }

        editReminder.error = null

        if (ReminderNotifications.canPost(this)) {
            completeSave(text, editingId, persistent)
            return
        }

        val needsRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

        if (needsRuntimePermission) {
            pendingText = text
            pendingId = editingId
            pendingPersistent = persistent
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQUEST_NOTIFICATIONS
            )
        } else {
            showNotificationSettingsDialog(text, editingId, persistent)
        }
    }

    private fun completeSave(text: String, id: Long?, persistent: Boolean) {
        val existingId = id
        val updated = existingId != null &&
            ReminderStore.update(this, existingId, text, persistent)
        val reminderId = if (updated) existingId!! else ReminderStore.insert(this, text, persistent)

        if (reminderId <= 0) {
            editReminder.error = getString(R.string.error_save)
            return
        }

        if (!ReminderNotifications.show(this, reminderId, text, persistent)) {
            if (!updated) ReminderStore.delete(this, reminderId)
            editReminder.error = getString(R.string.error_permission)
            Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show()
            return
        }

        getSystemService(InputMethodManager::class.java)
            .hideSoftInputFromWindow(editReminder.windowToken, 0)
        Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun showNotificationSettingsDialog(text: String?, id: Long?, persistent: Boolean) {
        if (isFinishing) return

        AlertDialog.Builder(this)
            .setTitle(R.string.permission_dialog_title)
            .setMessage(R.string.permission_dialog_message)
            .setPositiveButton(R.string.open_settings) { _, _ ->
                pendingText = text
                pendingId = id
                pendingPersistent = persistent
                waitingForSettings = true
                try {
                    startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    )
                } catch (error: Exception) {
                    waitingForSettings = false
                    pendingText = null
                    pendingId = null
                    Toast.makeText(
                        this,
                        R.string.error_open_settings,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    @Suppress("DEPRECATION")
    private fun configureTransparentWindow() {
        window.setBackgroundDrawableResource(android.R.color.transparent)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        } else {
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    private fun applyInsets(root: View) {
        root.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.ime()
                )
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(
                    insets.systemWindowInsetLeft,
                    insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight,
                    insets.systemWindowInsetBottom
                )
            }
            insets
        }
        root.requestApplyInsets()
    }

    private fun showKeyboard() {
        editReminder.post {
            getSystemService(InputMethodManager::class.java)
                .showSoftInput(editReminder, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    companion object {
        const val EXTRA_REMINDER_ID = "lembrete_id"
        const val ACTION_EDIT = "com.notefication.app.ACTION_EDIT_REMINDER"
        private const val REQUEST_NOTIFICATIONS = 100
    }
}
