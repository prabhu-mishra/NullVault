package com.example.nullvault.autofill

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.example.nullvault.R
import com.example.nullvault.data.model.AutofillSave
import com.example.nullvault.data.model.AutofillSaveOutcome
import com.example.nullvault.data.repository.AccountRepository
import com.example.nullvault.data.repository.VaultStorageLock
import com.example.nullvault.utils.DeviceAuthentication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Runs after the user taps Save in Android's autofill prompt: authenticates, then writes the login. */
@RequiresApi(Build.VERSION_CODES.O)
class AutofillSaveActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (savedInstanceState != null) return
        if (DeviceAuthentication.isAvailable(this)) {
            DeviceAuthentication.authenticate(this, onSuccess = ::save, onUnavailable = { finish() }, onFailure = {})
        } else {
            save()
        }
    }

    private fun save() {
        val password = intent.getStringExtra(EXTRA_PASSWORD).orEmpty()
        val packageName = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        if (password.isEmpty() || packageName.isEmpty()) return finish()
        lifecycleScope.launch {
            val message = runCatching {
                VaultStorageLock.mutex.withLock {
                    withContext(Dispatchers.IO) {
                        val repository = AccountRepository(applicationContext)
                        val result = AutofillSave.apply(
                            accounts = repository.loadAccounts(),
                            packageName = packageName,
                            webDomain = intent.getStringExtra(EXTRA_WEB_DOMAIN),
                            appLabel = intent.getStringExtra(EXTRA_APP_LABEL).orEmpty(),
                            username = intent.getStringExtra(EXTRA_USERNAME).orEmpty(),
                            password = password
                        )
                        if (result.outcome != AutofillSaveOutcome.AlreadySaved) repository.saveAccounts(result.accounts)
                        when (result.outcome) {
                            AutofillSaveOutcome.Added -> getString(R.string.autofill_saved, result.service)
                            AutofillSaveOutcome.PasswordUpdated -> getString(R.string.autofill_password_updated, result.service)
                            AutofillSaveOutcome.AlreadySaved -> getString(R.string.autofill_already_saved, result.service)
                        }
                    }
                }
            }.getOrElse { getString(R.string.autofill_save_failed) }
            Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
            finish()
        }
    }

    companion object {
        const val EXTRA_PACKAGE = "com.example.nullvault.autofill.save.PACKAGE"
        const val EXTRA_WEB_DOMAIN = "com.example.nullvault.autofill.save.WEB_DOMAIN"
        const val EXTRA_APP_LABEL = "com.example.nullvault.autofill.save.APP_LABEL"
        const val EXTRA_USERNAME = "com.example.nullvault.autofill.save.USERNAME"
        const val EXTRA_PASSWORD = "com.example.nullvault.autofill.save.PASSWORD"
    }
}
