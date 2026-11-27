package com.example.nullvault

import android.net.Uri
import android.os.Bundle
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity

/** Debug-only harness for exercising SAF contracts without reading or writing vault data. */
class BackupPickerContractTestActivity : FragmentActivity() {
    private lateinit var createLauncher: ActivityResultLauncher<String>
    private lateinit var openLauncher: ActivityResultLauncher<Array<String>>
    var createResult: ((Uri?) -> Unit)? = null
    var openResult: ((Uri?) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) {
            createResult?.invoke(it)
        }
        openLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) {
            openResult?.invoke(it)
        }
    }

    fun launchCreatePicker() = createLauncher.launch("NullVault-Contract-Test.nvb")

    fun launchOpenPicker() = openLauncher.launch(
        arrayOf("application/octet-stream", "application/vnd.nullvault.encrypted-backup", "*/*")
    )
}
