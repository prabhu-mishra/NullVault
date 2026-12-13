package com.example.nullvault.autofill

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.autofill.Dataset
import android.service.autofill.FillResponse
import android.view.WindowManager
import android.view.autofill.AutofillId
import android.view.autofill.AutofillManager
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.example.nullvault.R
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AutofillMatcher
import com.example.nullvault.data.repository.AccountRepository
import com.example.nullvault.utils.DeviceAuthentication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Authenticates the user, then answers the autofill request with matching logins. */
@RequiresApi(Build.VERSION_CODES.O)
class AutofillAuthActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (savedInstanceState != null) return // The prompt survives recreation on its own.
        if (DeviceAuthentication.isAvailable(this)) {
            DeviceAuthentication.authenticate(
                this,
                onSuccess = ::respond,
                onUnavailable = { finishCancelled() },
                onFailure = {} // BiometricPrompt lets the user retry.
            )
        } else {
            // No screen lock is set up, so there is nothing to authenticate against.
            respond()
        }
    }

    private fun respond() {
        val usernameId = IntentCompat.getParcelableExtra(intent, EXTRA_USERNAME_ID, AutofillId::class.java)
        val passwordId = IntentCompat.getParcelableExtra(intent, EXTRA_PASSWORD_ID, AutofillId::class.java)
        val packageName = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val webDomain = intent.getStringExtra(EXTRA_WEB_DOMAIN)
        if (usernameId == null && passwordId == null) return finishCancelled()

        lifecycleScope.launch {
            val matches = runCatching {
                withContext(Dispatchers.IO) {
                    AutofillMatcher.match(AccountRepository(applicationContext).loadAccounts(), packageName, webDomain)
                }
            }.getOrElse {
                Toast.makeText(this@AutofillAuthActivity, R.string.autofill_vault_error, Toast.LENGTH_LONG).show()
                return@launch finishCancelled()
            }
            if (matches.isEmpty()) {
                Toast.makeText(this@AutofillAuthActivity, getString(R.string.autofill_no_match, webDomain ?: packageName), Toast.LENGTH_LONG).show()
                return@launch finishCancelled()
            }
            val response = FillResponse.Builder().apply {
                matches.take(MAX_DATASETS).forEach { addDataset(dataset(it, usernameId, passwordId)) }
                saveInfoFor(usernameId, passwordId)?.let(::setSaveInfo)
            }.build()
            setResult(Activity.RESULT_OK, Intent().putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, response))
            finish()
        }
    }

    @Suppress("DEPRECATION") // Dataset.Builder(RemoteViews) and setValue(id, value) are the API 26-32 path.
    private fun dataset(account: Account, usernameId: AutofillId?, passwordId: AutofillId?): Dataset {
        val subtitle = account.username.ifBlank { account.nickname }.ifBlank { getString(R.string.autofill_no_username) }
        val presentation = RemoteViews(packageName, R.layout.autofill_item).apply {
            setTextViewText(R.id.autofill_title, account.service)
            setTextViewText(R.id.autofill_subtitle, subtitle)
        }
        return Dataset.Builder(presentation).apply {
            if (usernameId != null) setValue(usernameId, AutofillValue.forText(account.username))
            if (passwordId != null) setValue(passwordId, AutofillValue.forText(account.password))
        }.build()
    }

    private fun finishCancelled() {
        setResult(Activity.RESULT_CANCELED)
        finish()
    }

    companion object {
        const val EXTRA_USERNAME_ID = "com.example.nullvault.autofill.USERNAME_ID"
        const val EXTRA_PASSWORD_ID = "com.example.nullvault.autofill.PASSWORD_ID"
        const val EXTRA_PACKAGE = "com.example.nullvault.autofill.PACKAGE"
        const val EXTRA_WEB_DOMAIN = "com.example.nullvault.autofill.WEB_DOMAIN"
        private const val MAX_DATASETS = 8
    }
}
