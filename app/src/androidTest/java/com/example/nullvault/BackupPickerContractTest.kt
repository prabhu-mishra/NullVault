package com.example.nullvault

import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class BackupPickerContractTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    @Test
    fun createDocumentPickerLaunchesAndReturnsCancel() = verifyCancel { activity ->
        activity.launchCreatePicker()
    }

    @Test
    fun openDocumentPickerLaunchesAndReturnsCancel() = verifyCancel { activity ->
        activity.launchOpenPicker()
    }

    private fun verifyCancel(launch: (BackupPickerContractTestActivity) -> Unit) {
        val resultReturned = CountDownLatch(1)
        val returnedUri = AtomicReference<Uri?>(Uri.EMPTY)
        val scenario = ActivityScenario.launch(BackupPickerContractTestActivity::class.java)
        try {
            scenario.onActivity { activity ->
                activity.createResult = { uri -> returnedUri.set(uri); resultReturned.countDown() }
                activity.openResult = { uri -> returnedUri.set(uri); resultReturned.countDown() }
                launch(activity)
            }
            instrumentation.waitForIdleSync()
            SystemClock.sleep(1_500)
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            assertTrue("Picker cancellation callback was not received", resultReturned.await(10, TimeUnit.SECONDS))
            assertNull("Cancel should return a null URI", returnedUri.get())
        } finally {
            scenario.close()
        }
    }
}
