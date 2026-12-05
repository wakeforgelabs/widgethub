package com.widgethub.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import com.widgethub.app.widgets.QuickDialWidget

/**
 * Configure screen for the Quick Dial widget. Opens automatically when
 * the widget is added (android:configure) and again when an unconfigured
 * widget is tapped. Picks a contact's phone number via the system contact
 * picker — the widget then dials it with ACTION_DIAL (no permission
 * needed to dial). Same appWidgetId / RESULT_OK pattern as
 * CountdownConfigActivity.
 */
class QuickDialConfigActivity : AppCompatActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    private val pickContact = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            // User backed out of the picker without choosing anyone.
            finish()
            return@registerForActivityResult
        }
        val contactUri = result.data?.data
        if (contactUri == null || appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return@registerForActivityResult
        }
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
        try {
            contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    )
                    val numberIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                    )
                    val name = if (nameIndex >= 0) cursor.getString(nameIndex) ?: "" else ""
                    val number = if (numberIndex >= 0) cursor.getString(numberIndex) ?: "" else ""
                    if (name.isNotBlank() && number.isNotBlank()) {
                        WidgetHubPrefs.prefs(this).edit {
                            putString(WidgetHubPrefs.quickDialNameKey(appWidgetId), name)
                            putString(WidgetHubPrefs.quickDialNumberKey(appWidgetId), number)
                        }
                        QuickDialWidget.refreshOne(this, appWidgetId)
                        val resultIntent = Intent().apply {
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        }
                        setResult(Activity.RESULT_OK, resultIntent)
                        finish()
                        return@registerForActivityResult
                    }
                }
            }
        } catch (e: SecurityException) {
            Toast.makeText(this, "Contacts permission needed", Toast.LENGTH_SHORT).show()
        }
        Toast.makeText(this, "Could not read that contact", Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quick_dial_config)

        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // Show the contact already picked, if re-configuring.
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val current = WidgetHubPrefs.prefs(this).getString(
                WidgetHubPrefs.quickDialNameKey(appWidgetId), "",
            ) ?: ""
            if (current.isNotBlank()) {
                findViewById<TextView>(R.id.current_contact).text = "Current: $current"
            }
        }

        findViewById<Button>(R.id.pick_button).setOnClickListener { launchPicker() }
        // Open the picker straight away — picking is the whole point of
        // this screen. The button re-opens it if the user backs out.
        launchPicker()
    }

    private fun launchPicker() {
        val pickIntent = Intent(
            Intent.ACTION_PICK,
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        )
        pickContact.launch(pickIntent)
    }
}
