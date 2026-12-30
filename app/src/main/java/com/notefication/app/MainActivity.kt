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
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var editReminder: EditText
    private var pendingText: String? = null
    private var waitingForSettings = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureTransparentWindow()
        setContentView(R.layout.activity_main)

        editReminder = findViewById(R.id.edit_reminder)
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

        editReminder.setText(ReminderStore.getText(this))
        editReminder.setSelection(editReminder.text.length)
        applyInsets(root)
        editReminder.requestFocus()
        showKeyboard()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        editReminder.requestFocus()
        showKeyboard()
    }

    override fun onResume() {
        super.onResume()
        if (!waitingForSettings) return

        waitingForSettings = false
        val text = pendingText
        pendingText = null
        if (text != null && ReminderNotifications.canPost(this)) {
            completeSave(text)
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
        pendingText = null
        val granted = grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED

        if (granted && text != null) {
            completeSave(text)
            return
        }

        editReminder.error = getString(R.string.error_permission)
        Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show()

        val cannotAskAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        if (cannotAskAgain) {
            showNotificationSettingsDialog(text)
        }
    }

    private fun saveReminder() {
        val text = editReminder.text.toString().trim()

        if (text.isEmpty()) {
            if (ReminderStore.getText(this).isNotEmpty()) {
                ReminderStore.clear(this)
                ReminderNotifications.cancel(this)
                Toast.makeText(this, R.string.removed, Toast.LENGTH_SHORT).show()
                finish()
            } else {
                editReminder.error = getString(R.string.error_empty)
            }
            return
        }

        editReminder.error = null

        if (ReminderNotifications.canPost(this)) {
            completeSave(text)
            return
        }

        val needsRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

        if (needsRuntimePermission) {
            pendingText = text
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQUEST_NOTIFICATIONS
            )
        } else {
            showNotificationSettingsDialog(text)
        }
    }

    private fun completeSave(text: String) {
        if (!ReminderNotifications.show(this, text)) {
            editReminder.error = getString(R.string.error_permission)
            Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show()
            return
        }

        ReminderStore.save(this, text)
        getSystemService(InputMethodManager::class.java)
            .hideSoftInputFromWindow(editReminder.windowToken, 0)
        Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun showNotificationSettingsDialog(text: String?) {
        if (isFinishing) return

        AlertDialog.Builder(this)
            .setTitle(R.string.permission_dialog_title)
            .setMessage(R.string.permission_dialog_message)
            .setPositiveButton(R.string.open_settings) { _, _ ->
                pendingText = text
                waitingForSettings = true
                try {
                    startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    )
                } catch (error: Exception) {
                    waitingForSettings = false
                    pendingText = null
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

    private companion object {
        const val REQUEST_NOTIFICATIONS = 100
    }
}
