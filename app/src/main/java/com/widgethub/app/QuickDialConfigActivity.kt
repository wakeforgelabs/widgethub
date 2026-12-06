package com.widgethub.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.widgethub.app.ui.RaisedCard
import com.widgethub.app.ui.WidgetHubPurple
import com.widgethub.app.ui.WidgetHubTheme
import com.widgethub.app.ui.darkTintOf
import com.widgethub.app.widgets.QuickDialWidget

class QuickDialConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    private val pickContact = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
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
                    val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val name = if (nameIndex >= 0) cursor.getString(nameIndex) ?: "" else ""
                    val number = if (numberIndex >= 0) cursor.getString(numberIndex) ?: "" else ""
                    if (name.isNotBlank() && number.isNotBlank()) {
                        WidgetHubPrefs.prefs(this).edit {
                            putString(WidgetHubPrefs.quickDialNameKey(appWidgetId), name)
                            putString(WidgetHubPrefs.quickDialNumberKey(appWidgetId), number)
                        }
                        QuickDialWidget.refreshOne(this, appWidgetId)
                        val resultIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(Activity.RESULT_OK, resultIntent)
                        finish()
                        return@registerForActivityResult
                    }
                }
            }
        } catch (_: SecurityException) {
            Toast.makeText(this, "Contacts permission needed", Toast.LENGTH_SHORT).show()
        }
        Toast.makeText(this, "Could not read that contact", Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val current = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetHubPrefs.prefs(this).getString(WidgetHubPrefs.quickDialNameKey(appWidgetId), "") ?: ""
        } else ""
        val accent = Color(WidgetHubPrefs.accent(this))
        val themeBg = darkTintOf(Color(WidgetHubPrefs.themeBackground(WidgetHubPrefs.themeId(this))))

        setContent {
            WidgetHubTheme(accent = accent, themeBackground = themeBg) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(themeBg)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { finish() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            "Quick Dial",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    RaisedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                if (current.isNotBlank()) "Current contact: $current" else "No contact selected yet",
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "Pick a contact to dial directly from your home screen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            )
                        }
                    }

                    Button(
                        onClick = { launchPicker() },
                        colors = ButtonDefaults.buttonColors(containerColor = WidgetHubPurple),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text("Choose Contact", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (savedInstanceState == null && current.isBlank()) {
            launchPicker()
        }
    }

    private fun launchPicker() {
        try {
            pickContact.launch(
                Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI),
            )
        } catch (_: Exception) {
            Toast.makeText(this, "No contacts app found", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
