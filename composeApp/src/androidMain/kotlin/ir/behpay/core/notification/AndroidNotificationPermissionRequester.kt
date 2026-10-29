package ir.behpay.core.notification

import android.app.Activity
import kotlinx.coroutines.suspendCancellableCoroutine
import java.lang.ref.WeakReference
import kotlin.coroutines.resume

object AndroidNotificationPermissionRequester {
    private var activityRef: WeakReference<Activity>? = null
    private var promptCallback: (((Boolean) -> Unit) -> Unit)? = null

    fun register(activity: Activity, onPromptRequested: ((Boolean) -> Unit) -> Unit) {
        activityRef = WeakReference(activity)
        promptCallback = onPromptRequested
    }

    fun unregister() {
        activityRef = null
        promptCallback = null
    }

    suspend fun requestPrompt(): Boolean = suspendCancellableCoroutine { continuation ->
        val callback = promptCallback
        val activity = activityRef?.get()
        if (callback != null && activity != null && !activity.isFinishing && !activity.isDestroyed) {
            activity.runOnUiThread {
                try {
                    callback.invoke { isGranted ->
                        if (continuation.isActive) {
                            continuation.resume(isGranted)
                        }
                    }
                } catch (_: Exception) {
                    if (continuation.isActive) {
                        continuation.resume(false)
                    }
                }
            }
        } else {
            continuation.resume(false)
        }
    }
}
