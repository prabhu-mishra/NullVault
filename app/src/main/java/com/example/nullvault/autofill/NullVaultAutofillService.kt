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
            .apply { saveInfoFor(fields.usernameId, fields.passwordId)?.let(::setSaveInfo) }
            .build()
        callback.onSuccess(response)
    }

    /** Asks the user, after they sign in, whether to save the login. Nothing is saved without their consent. */
    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        // A login may span screens (username first, then password): read the newest values from every step.
        var username = ""
        var password = ""
        var packageName = ""
        var webDomain: String? = null
        for (context in request.fillContexts.asReversed()) {
            val fields = runCatching { AutofillFieldParser.parse(context.structure) }.getOrNull() ?: continue
            if (packageName.isEmpty()) packageName = fields.packageName
            if (webDomain == null) webDomain = fields.webDomain
            if (password.isEmpty()) fields.passwordId?.let { AutofillFieldParser.textValue(context.structure, it) }?.let { password = it }
            if (username.isBlank()) fields.usernameId?.let { AutofillFieldParser.textValue(context.structure, it) }?.let { username = it.trim() }
        }
        if (password.isEmpty() || packageName.isEmpty() || packageName == this.packageName) {
            callback.onSuccess()
            return
        }
        val intent = Intent(this, AutofillSaveActivity::class.java)
            .putExtra(AutofillSaveActivity.EXTRA_PACKAGE, packageName)
            .putExtra(AutofillSaveActivity.EXTRA_WEB_DOMAIN, webDomain)
            .putExtra(AutofillSaveActivity.EXTRA_APP_LABEL, appLabel(packageName))
            .putExtra(AutofillSaveActivity.EXTRA_USERNAME, username)
            .putExtra(AutofillSaveActivity.EXTRA_PASSWORD, password)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val flags = PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
            callback.onSuccess(PendingIntent.getActivity(this, 0, intent, flags).intentSender)
        } else {
            // Android 8.x has no IntentSender variant; services could still start activities then.
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            callback.onSuccess()
        }
    }

    private fun appLabel(packageName: String): String = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName)

    private fun presentation(title: String, subtitle: String) = RemoteViews(packageName, R.layout.autofill_item).apply {
        setTextViewText(R.id.autofill_title, title)
        setTextViewText(R.id.autofill_subtitle, subtitle)
    }
}
