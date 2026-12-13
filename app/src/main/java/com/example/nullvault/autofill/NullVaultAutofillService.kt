package com.example.nullvault.autofill

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import com.example.nullvault.R

/**
 * Offers a single "Unlock NullVault" entry. No credentials leave the vault until the user
 * authenticates in [AutofillAuthActivity], which then returns the matching logins.
 */
@RequiresApi(Build.VERSION_CODES.O)
class NullVaultAutofillService : AutofillService() {
    override fun onFillRequest(request: FillRequest, cancellationSignal: CancellationSignal, callback: FillCallback) {
        val structure = request.fillContexts.lastOrNull()?.structure ?: return callback.onSuccess(null)
        val fields = runCatching { AutofillFieldParser.parse(structure) }.getOrNull()
        if (fields == null || fields.ids.isEmpty() || fields.packageName == packageName) {
            callback.onSuccess(null)
            return
        }
        val intent = Intent(this, AutofillAuthActivity::class.java)
            .putExtra(AutofillAuthActivity.EXTRA_USERNAME_ID, fields.usernameId)
            .putExtra(AutofillAuthActivity.EXTRA_PASSWORD_ID, fields.passwordId)
            .putExtra(AutofillAuthActivity.EXTRA_PACKAGE, fields.packageName)
            .putExtra(AutofillAuthActivity.EXTRA_WEB_DOMAIN, fields.webDomain)
        // Mutable: the framework adds the assist structure to the intent before starting it.
        val flags = PendingIntent.FLAG_CANCEL_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
        val pendingIntent = PendingIntent.getActivity(this, request.id, intent, flags)
        val label = fields.webDomain ?: appLabel(fields.packageName)
        val presentation = presentation(getString(R.string.autofill_unlock), label)
        val response = FillResponse.Builder()
            .setAuthentication(fields.ids.toTypedArray(), pendingIntent.intentSender, presentation)
            .build()
        callback.onSuccess(response)
    }

    // NullVault does not offer to save logins from other apps yet, so no SaveInfo is ever requested.
    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) = callback.onSuccess()

    private fun appLabel(packageName: String): String = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName)

    private fun presentation(title: String, subtitle: String) = RemoteViews(packageName, R.layout.autofill_item).apply {
        setTextViewText(R.id.autofill_title, title)
        setTextViewText(R.id.autofill_subtitle, subtitle)
    }
}
