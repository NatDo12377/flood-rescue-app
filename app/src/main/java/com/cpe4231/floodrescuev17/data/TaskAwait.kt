package com.cpe4231.floodrescuev17.data

import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * รอผลของ Task (Firebase / Google Play services) แบบ suspend
 * โดยไม่ต้องเพิ่มไลบรารี kotlinx-coroutines-play-services
 *
 * @param onCancel เรียกเมื่อ coroutine ถูกยกเลิก (เช่น ยกเลิกการค้นหา GPS)
 */
suspend fun <T> Task<T>.awaitResult(onCancel: () -> Unit = {}): T =
    suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result -> continuation.resume(result) }
        addOnFailureListener { error -> continuation.resumeWithException(error) }
        addOnCanceledListener { continuation.cancel() }
        continuation.invokeOnCancellation { onCancel() }
    }
