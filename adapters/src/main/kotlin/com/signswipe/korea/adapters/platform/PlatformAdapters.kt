package com.signswipe.korea.adapters.platform

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.signswipe.korea.application.*
import com.signswipe.korea.domain.ScanCandidate
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.net.URI
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.random.Random

class SystemClockAdapter @Inject constructor() : ClockPort {
    override fun now(): Instant = Instant.now()
    override fun today(): LocalDate = LocalDate.now(ZoneId.systemDefault())
}

class KotlinRandomizer @Inject constructor() : RandomizerPort {
    override fun sessionSize(candidateCount: Int): Int = if (candidateCount >= 8 && Random.nextBoolean()) 8 else candidateCount.coerceAtMost(7)
    override fun <T> shuffle(values: List<T>): List<T> = values.shuffled()
    override fun id(): String = UUID.randomUUID().toString()
}

@Singleton
class Media3AudioPlayer @Inject constructor(
    @ApplicationContext context: Context,
) : AudioPlayerPort {
    private val player = ExoPlayer.Builder(context).build()

    override suspend fun play(asset: String, speed: Float): Result<Unit> = runCatching {
        player.stop()
        player.setMediaItem(MediaItem.fromUri("asset:///$asset"))
        player.playbackParameters = PlaybackParameters(speed)
        player.prepare()
        player.play()
    }

    override fun stop() = player.stop()
}

class MlKitKoreanOcr @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : OcrPort {
    private val recognizer = TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())

    override suspend fun recognize(uri: URI): Result<List<ScanCandidate>> = runCatching {
        val image = InputImage.fromFilePath(context, Uri.parse(uri.toString()))
        suspendCancellableCoroutine { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    val candidates = result.textBlocks.flatMap { block -> block.lines }.mapNotNull { line ->
                        line.text.trim().takeIf { it.isNotEmpty() }?.let { ScanCandidate(it, line.confidence ?: 0f) }
                    }.sortedByDescending { it.confidence }
                    if (continuation.isActive) continuation.resume(candidates)
                    deleteTemporaryCapture(uri)
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(emptyList())
                    deleteTemporaryCapture(uri)
                }
        }
    }

    private fun deleteTemporaryCapture(uri: URI) {
        if (uri.scheme != "file") return
        val file = File(uri)
        if (file.parentFile == context.cacheDir && file.name.startsWith("sign-capture-")) file.delete()
    }
}

@Singleton
class LocalAuthAdapter @Inject constructor() : AuthPort {
    private val auth = MutableStateFlow(AuthState())
    override val state: Flow<AuthState> get() = auth

    override suspend fun signInAnonymously(): Result<Unit> = runCatching { auth.value = AuthState("local-${UUID.randomUUID()}", true) }
    override suspend fun signOut(): Result<Unit> = runCatching { auth.value = AuthState() }
    override suspend fun deleteAccount(): Result<Unit> = signOut()
}

@Singleton
class LocalSyncAdapter @Inject constructor(private val clock: ClockPort) : SyncPort {
    private val sync = MutableStateFlow(SyncState())
    override val state: Flow<SyncState> get() = sync
    override suspend fun synchronize(): Result<Unit> = runCatching {
        sync.value = SyncState(running = true, pending = sync.value.pending)
        sync.value = SyncState(lastSuccess = clock.now())
    }
}

@Singleton
class BundledContentUpdateAdapter @Inject constructor() : ContentUpdatePort {
    override suspend fun checkAndStage(): Result<ContentUpdate> = Result.success(ContentUpdate("1.0.0", true, "bundled"))
    override suspend fun activate(version: String): Result<Unit> = runCatching { require(version.isNotBlank()) }
    override suspend fun rollback(): Result<Unit> = Result.success(Unit)
}

class SafeFeatureFlags @Inject constructor(private val clock: ClockPort) : FeatureFlagPort {
    private val resolver = FeatureFlagResolver(FeatureFlag.entries.associateWith { it != FeatureFlag.REMOTE_CONTENT })
    override fun enabled(flag: FeatureFlag): Boolean = resolver.resolve(flag, snapshot = null, now = clock.now())
}

class PrivacyFirstEventTracker @Inject constructor() : EventTrackerPort {
    override fun track(name: String, attributes: Map<String, String>) {
        // Intentionally no-op until explicit analytics consent is implemented.
    }
}
