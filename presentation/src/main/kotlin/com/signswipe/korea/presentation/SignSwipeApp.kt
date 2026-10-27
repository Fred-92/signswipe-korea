package com.signswipe.korea.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import com.signswipe.korea.domain.*
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

private val Ink = Color(0xFF172033)
private val Brand = Color(0xFF1677FF)
private val Orange = Color(0xFFF47B20)
private val Canvas = Color(0xFFF5F7FB)

@Composable
fun SignSwipeApp(viewModel: SignSwipeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(state.loading, state.settings.locale.value) {
        if (!state.loading) {
            val selectedLocale = state.settings.locale.value
            if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != selectedLocale) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(selectedLocale))
            }
        }
    }
    MaterialTheme(
        colorScheme = lightColorScheme(primary = Brand, secondary = Orange, background = Canvas, surface = Color.White),
        typography = Typography(titleLarge = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)),
    ) {
        Surface(Modifier.fillMaxSize().testTag("app_root"), color = Canvas) {
            Box(Modifier.fillMaxSize()) {
                if (state.session != null) {
                    LearnScreen(state, viewModel)
                } else {
                    AppShell(state, viewModel)
                }
                state.message?.let { message ->
                    Snackbar(
                        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp),
                    ) { Text(localizedMessage(message)) }
                    LaunchedEffect(message) {
                        delay(2_500)
                        viewModel.consumeMessage()
                    }
                }
            }
            if (state.onboardingVisible) Onboarding(viewModel::dismissOnboarding)
        }
    }
}

@Composable
private fun AppShell(state: AppUiState, vm: SignSwipeViewModel) {
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                listOf(
                    AppTab.HOME to R.string.home,
                    AppTab.REVIEW to R.string.review,
                    AppTab.SCAN to R.string.scan,
                    AppTab.ME to R.string.me,
                ).forEach { (tab, label) ->
                    NavigationBarItem(
                        selected = state.tab == tab,
                        onClick = { vm.selectTab(tab) },
                        icon = { Text(tab.symbol, fontSize = 18.sp) },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (state.tab) {
                AppTab.HOME -> HomeScreen(state, vm)
                AppTab.REVIEW -> ReviewScreen(state, vm)
                AppTab.SCAN -> ScanScreen(state, vm)
                AppTab.ME -> MeScreen(state, vm)
            }
        }
    }
}

private val AppTab.symbol: String get() = when (this) {
    AppTab.HOME -> "⌂"; AppTab.REVIEW -> "↩"; AppTab.SCAN -> "◎"; AppTab.ME -> "●"
}

@Composable
private fun HomeScreen(state: AppUiState, vm: SignSwipeViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("home_screen"),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Text(stringResource(R.string.hello), color = Brand, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.ready), fontSize = 30.sp, fontWeight = FontWeight.Black, color = Ink)
        }
        item {
            ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.todays_pick), color = Brand, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.learned_summary, state.progress.learned), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Text(stringResource(R.string.streak_review_summary, state.progress.streakDays, state.progress.reviewCount), color = Color.Gray)
                    }
                    CircularProgressIndicator(
                        progress = { (state.progress.learned % 24) / 24f },
                        modifier = Modifier.size(62.dp),
                        strokeWidth = 7.dp,
                    )
                }
            }
        }
        item { Text(stringResource(R.string.explore_decks), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold) }
        items(state.decks.chunked(2)) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { deck ->
                    DeckCard(deck, Modifier.weight(1f).testTag("deck_${deck.id.value}")) { vm.startDeck(deck.id) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item {
            OutlinedButton(onClick = { vm.selectTab(AppTab.REVIEW) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("↩  ${stringResource(R.string.review_saved)} (${state.progress.reviewCount})")
            }
        }
    }
}

@Composable
private fun DeckCard(deck: Deck, modifier: Modifier, onClick: () -> Unit) {
    val title = localizedDeckTitle(deck.id)
    ElevatedCard(onClick = onClick, modifier = modifier.height(164.dp), shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Text(when (deck.id.value) { "food" -> "🍲"; "daily" -> "🏪"; "transit" -> "🚇"; else -> "💊" }, fontSize = 28.sp)
            Column {
                Text(title, fontWeight = FontWeight.ExtraBold)
                Text(stringResource(R.string.cards_per_session, deck.cardIds.size), color = Color.Gray, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun LearnScreen(state: AppUiState, vm: SignSwipeViewModel) {
    val session = checkNotNull(state.session)
    val current = state.cardStack.firstOrNull()
    Column(Modifier.fillMaxSize().background(Ink).systemBarsPadding().testTag("learn_screen")) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = vm::closeLesson) { Text("×", color = Color.White, fontSize = 28.sp) }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.lesson_summary, localizedDeckTitle(session.deckId), session.orderedCards.size), color = Color.White, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(
                    progress = { session.currentIndex.toFloat() / session.orderedCards.size },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    color = Brand,
                    trackColor = Color.White.copy(alpha = .2f),
                )
            }
            IconButton(onClick = vm::reportCard) { Text("···", color = Color.White, fontWeight = FontWeight.Black) }
        }
        if (current != null) {
            StudyStack(state.cardStack, session.stage, state.settings.locale, state.settings.reduceMotion, vm, Modifier.weight(1f))
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActionButton(stringResource(R.string.dont_know), Orange, Modifier.weight(1f).testTag("show_answer"), enabled = !state.processing && session.stage == SessionStage.QUESTION, vm::revealUnknown)
                ActionButton("↩\n${stringResource(R.string.undo)}", Color.DarkGray, Modifier.width(72.dp).testTag("undo"), enabled = session.canUndo && !state.processing, vm::undo)
                ActionButton(stringResource(R.string.know_it), Brand, Modifier.weight(1f).testTag("known"), enabled = !state.processing && session.stage == SessionStage.QUESTION, vm::answerKnown)
            }
        }
    }
    if (session.isComplete) CompleteSheet(session, vm)
}

@Composable
private fun localizedDeckTitle(deckId: DeckId): String = when (deckId.value) {
    "food" -> stringResource(R.string.deck_food)
    "daily" -> stringResource(R.string.deck_daily)
    "transit" -> stringResource(R.string.deck_transit)
    "safety" -> stringResource(R.string.deck_safety)
    else -> stringResource(R.string.review)
}

@Composable
private fun localizedMessage(key: String): String = when (key) {
    "audio_unavailable" -> stringResource(R.string.audio_unavailable)
    "scan_empty" -> stringResource(R.string.scan_empty)
    "scan_saved" -> stringResource(R.string.scan_saved)
    "scan_unmatched" -> stringResource(R.string.scan_unmatched)
    "auth_failed" -> stringResource(R.string.auth_failed)
    "sync_failed" -> stringResource(R.string.sync_failed)
    "reset_failed" -> stringResource(R.string.reset_failed)
    "report_opened" -> stringResource(R.string.report_opened)
    else -> stringResource(R.string.operation_failed)
}

@Composable
private fun StudyStack(cards: List<SignCard>, stage: SessionStage, locale: LocaleTag, reduceMotion: Boolean, vm: SignSwipeViewModel, modifier: Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        cards.take(3).asReversed().forEachIndexed { reversedIndex, card ->
            val depth = cards.take(3).lastIndex - reversedIndex
            if (depth == 0) {
                DraggableStudyCard(card, stage, locale, reduceMotion, maxWidth, vm)
            } else {
                PhotoCard(card, stage = SessionStage.QUESTION, locale = locale, modifier = Modifier.fillMaxSize().padding(top = (depth * 10).dp, start = (depth * 7).dp, end = (depth * 7).dp).graphicsLayer { scaleX = 1f - depth * .035f; scaleY = scaleX }, vm = vm)
            }
        }
    }
}

@Composable
private fun DraggableStudyCard(card: SignCard, stage: SessionStage, locale: LocaleTag, reduceMotion: Boolean, width: androidx.compose.ui.unit.Dp, vm: SignSwipeViewModel) {
    var dragX by remember(card.id) { mutableFloatStateOf(0f) }
    val context = LocalContext.current
    val threshold = with(LocalDensity.current) { width.toPx() * .28f }
    Box(
        Modifier.fillMaxSize()
            .offset { IntOffset(dragX.roundToInt(), 0) }
            .graphicsLayer { rotationZ = if (reduceMotion) 0f else dragX / 28f }
            .pointerInput(card.id, stage) {
                if (stage != SessionStage.QUESTION) return@pointerInput
                detectDragGestures(
                    onDragEnd = {
                        when {
                            dragX > threshold -> vm.answerKnown()
                            dragX < -threshold -> vm.revealUnknown()
                        }
                        dragX = 0f
                    },
                    onDragCancel = { dragX = 0f },
                    onDrag = { change, amount -> change.consume(); dragX += amount.x },
                )
            }
            .semantics {
                contentDescription = context.getString(R.string.a11y_sign, card.korean)
                customActions = listOf(
                    CustomAccessibilityAction(context.getString(R.string.a11y_known)) { vm.answerKnown(); true },
                    CustomAccessibilityAction(context.getString(R.string.a11y_show)) { vm.revealUnknown(); true },
                    CustomAccessibilityAction(context.getString(R.string.play)) { vm.playAudio(); true },
                )
            },
    ) {
        PhotoCard(card, stage, locale, Modifier.fillMaxSize(), vm)
        if (dragX > 20) SwipeStamp(stringResource(R.string.swipe_known), Brand, Alignment.TopStart)
        if (dragX < -20) SwipeStamp(stringResource(R.string.swipe_show), Orange, Alignment.TopEnd)
    }
}

@Composable
private fun PhotoCard(card: SignCard, stage: SessionStage, locale: LocaleTag, modifier: Modifier, vm: SignSwipeViewModel) {
    ElevatedCard(modifier, shape = RoundedCornerShape(28.dp)) {
        Box(Modifier.fillMaxSize()) {
            AsyncImage(
                model = "file:///android_asset/${card.imageAsset}",
                contentDescription = stringResource(R.string.a11y_sign, card.korean),
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .76f)))))
            if (stage == SessionStage.QUESTION) {
                Column(Modifier.align(Alignment.BottomStart).padding(22.dp)) {
                    Text(card.korean, color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Black)
                    Text(stringResource(R.string.what_mean), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.question_hint), color = Color.White.copy(alpha = .82f))
                }
            } else {
                AnswerPanel(card, locale, vm, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun AnswerPanel(card: SignCard, locale: LocaleTag, vm: SignSwipeViewModel, modifier: Modifier = Modifier) {
    val content = card.content(locale)
    Column(
        modifier.fillMaxWidth().fillMaxHeight(.72f)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Color.White)
            .verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(card.korean, fontSize = 34.sp, fontWeight = FontWeight.Black); Text(card.romanization, color = Brand) }
            FilledIconButton(onClick = vm::playAudio, modifier = Modifier.size(52.dp)) { Text("▶") }
        }
        Text(content.meaning, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Orange)
        Detail(stringResource(R.string.word_parts), content.breakdown)
        Detail(stringResource(R.string.when_see), content.usageTip)
        Detail(stringResource(R.string.example), "${card.exampleKorean}\n${content.exampleTranslation}")
        Button(onClick = vm::saveReview, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("save_review_continue"), colors = ButtonDefaults.buttonColors(containerColor = Orange)) {
            Text(stringResource(R.string.save_continue), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable private fun Detail(label: String, body: String) { Column { Text(label, color = Brand, fontSize = 11.sp, fontWeight = FontWeight.Black); Text(body, lineHeight = 21.sp) } }
@Composable private fun SwipeStamp(text: String, color: Color, alignment: Alignment) { Box(Modifier.fillMaxSize().padding(30.dp), contentAlignment = alignment) { Text(text, color = color, fontWeight = FontWeight.Black, modifier = Modifier.border(3.dp, color, RoundedCornerShape(6.dp)).padding(8.dp)) } }

@Composable
private fun ActionButton(text: String, color: Color, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 58.dp), colors = ButtonDefaults.buttonColors(containerColor = color), contentPadding = PaddingValues(horizontal = 8.dp)) { Text(text, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold) }
}

@Composable
private fun CompleteSheet(session: StudySession, vm: SignSwipeViewModel) {
    AlertDialog(
        onDismissRequest = {},
        confirmButton = { Button(onClick = vm::closeLesson, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.back_home)) } },
        dismissButton = { TextButton(onClick = vm::undo, enabled = session.canUndo) { Text("↩ ${stringResource(R.string.undo)}") } },
        title = { Text("✓  ${stringResource(R.string.session_complete)}") },
        text = { Column { Text(stringResource(R.string.nice_work)); Spacer(Modifier.height(12.dp)); Text("${stringResource(R.string.known)}  ${session.knownCount}    ${stringResource(R.string.to_review)}  ${session.reviewCount}", fontWeight = FontWeight.ExtraBold) } },
    )
}

@Composable
private fun ReviewScreen(state: AppUiState, vm: SignSwipeViewModel) {
    LazyColumn(Modifier.fillMaxSize().testTag("review_screen"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.review), fontSize = 30.sp, fontWeight = FontWeight.Black) }
        if (state.reviewCards.isEmpty()) {
            item { EmptyState("✨", stringResource(R.string.nothing_review), stringResource(R.string.nothing_review_body)) }
        } else {
            items(state.reviewCards, key = { it.id.value }) { card ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage("file:///android_asset/${card.imageAsset}", null, Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        Column(Modifier.padding(start = 14.dp)) { Text(card.korean, fontSize = 22.sp, fontWeight = FontWeight.Black); Text(card.content(state.settings.locale).meaning); Text(card.romanization, color = Brand) }
                    }
                }
            }
            item {
                if (state.dueReviewCount > 0) {
                    Button(onClick = vm::startReview, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.review_due, state.dueReviewCount))
                    }
                } else {
                    Text(stringResource(R.string.review_due_later), color = Color.Gray)
                }
            }
        }
    }
}

@Composable
private fun ScanScreen(state: AppUiState, vm: SignSwipeViewModel) {
    var showCamera by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> uri?.let { vm.scan(it.toString()) } }
    val context = LocalContext.current
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> showCamera = granted }
    LazyColumn(Modifier.fillMaxSize().testTag("scan_screen"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text(stringResource(R.string.scan_title), fontSize = 30.sp, fontWeight = FontWeight.Black); Text(stringResource(R.string.scan_body), color = Color.Gray) }
        item {
            Box(Modifier.fillMaxWidth().height(270.dp).clip(RoundedCornerShape(24.dp)).background(Ink), contentAlignment = Alignment.Center) {
                if (showCamera) CameraPreview(onCaptured = { vm.scan(it) }) else Text(if (state.scanBusy) stringResource(R.string.scanning) else "▣", color = Color.White, fontSize = 48.sp)
                Box(Modifier.fillMaxSize().padding(34.dp).border(2.dp, Color.White.copy(alpha = .8f), RoundedCornerShape(18.dp)))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton({ picker.launch("image/*") }, Modifier.weight(1f).heightIn(min = 50.dp)) { Text(stringResource(R.string.gallery)) }
                OutlinedButton({
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) showCamera = true
                    else cameraPermission.launch(Manifest.permission.CAMERA)
                }, Modifier.weight(1f).heightIn(min = 50.dp)) { Text(stringResource(R.string.camera)) }
                Button(vm::demoScan, Modifier.weight(1f).heightIn(min = 50.dp)) { Text(stringResource(R.string.demo_scan)) }
            }
        }
        items(state.scanCandidates) { candidate ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.confidence, (candidate.confidence * 100).roundToInt()), color = Brand, fontWeight = FontWeight.Bold)
                    Text(candidate.text, fontSize = 32.sp, fontWeight = FontWeight.Black)
                    Button({ vm.saveScanCandidate(candidate) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.save_review)) }
                }
            }
        }
    }
}

@Composable
private fun CameraPreview(onCaptured: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var capture by remember { mutableStateOf<ImageCapture?>(null) }
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
    }
    DisposableEffect(lifecycleOwner, previewView) {
        val future = ProcessCameraProvider.getInstance(context)
        var disposed = false
        future.addListener({
            if (disposed) return@addListener
            val provider = future.get()
            val imageCapture = ImageCapture.Builder().build()
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
            capture = imageCapture
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            if (future.isDone) future.get().unbindAll()
            capture = null
        }
    }
    Box(Modifier.fillMaxSize()) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )
        FilledIconButton(
            onClick = {
                val file = File.createTempFile("sign-capture-", ".jpg", context.cacheDir)
                capture?.takePicture(
                    ImageCapture.OutputFileOptions.Builder(file).build(),
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(result: ImageCapture.OutputFileResults) = onCaptured(file.toURI().toString())
                        override fun onError(exception: ImageCaptureException) = file.delete().let { Unit }
                    },
                )
            },
            modifier = Modifier.align(Alignment.BottomCenter).padding(18.dp).size(58.dp),
        ) { Text("●", fontSize = 22.sp) }
    }
}

@Composable
private fun MeScreen(state: AppUiState, vm: SignSwipeViewModel) {
    var resetConfirm by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().testTag("me_screen"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text(stringResource(R.string.profile), fontSize = 30.sp, fontWeight = FontWeight.Black) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Metric(stringResource(R.string.learned), state.progress.learned.toString(), Modifier.weight(1f))
                Metric(stringResource(R.string.review), state.progress.reviewCount.toString(), Modifier.weight(1f))
                Metric(stringResource(R.string.day_streak), state.progress.streakDays.toString(), Modifier.weight(1f))
            }
        }
        item { Text(stringResource(R.string.weekly_activity), fontWeight = FontWeight.ExtraBold); WeeklyBars(state.progress.weeklyActivity) }
        item {
            SettingsCard {
                Text(stringResource(R.string.interface_language), fontWeight = FontWeight.Bold)
                Row { LanguageButton("en", stringResource(R.string.english), state, vm); LanguageButton("ja", stringResource(R.string.japanese), state, vm) }
                SettingSwitch(stringResource(R.string.slow_pronunciation), state.settings.slowPronunciation, vm::toggleSlow)
                SettingSwitch(stringResource(R.string.reduce_motion), state.settings.reduceMotion, vm::toggleMotion)
                Text(stringResource(R.string.typecast_voice), color = Color.Gray, fontSize = 12.sp)
            }
        }
        item {
            SettingsCard {
                Text(stringResource(R.string.account), fontWeight = FontWeight.Bold)
                if (state.authState.signedIn) {
                    Text(state.authState.userId.orEmpty(), color = Color.Gray)
                    Row { OutlinedButton(vm::synchronize) { Text(stringResource(R.string.sync_now)) }; Spacer(Modifier.width(8.dp)); TextButton(vm::signOut) { Text(stringResource(R.string.sign_out)) } }
                } else Button(vm::signIn) { Text(stringResource(R.string.sign_in)) }
            }
        }
        item { OutlinedButton({ resetConfirm = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.reset_data), color = Color.Red) } }
    }
    if (resetConfirm) AlertDialog(
        onDismissRequest = { resetConfirm = false },
        title = { Text(stringResource(R.string.reset_data)) },
        text = { Text(stringResource(R.string.reset_explanation)) },
        confirmButton = { TextButton({ resetConfirm = false; vm.reset(true) }) { Text(stringResource(R.string.reset_data), color = Color.Red) } },
        dismissButton = { TextButton({ resetConfirm = false }) { Text(stringResource(android.R.string.cancel)) } },
    )
}

@Composable private fun LanguageButton(tag: String, label: String, state: AppUiState, vm: SignSwipeViewModel) { FilterChip(selected = state.settings.locale.value == tag, onClick = { vm.changeLocale(tag) }, label = { Text(label) }, modifier = Modifier.padding(end = 8.dp)) }
@Composable private fun SettingSwitch(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) { Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) { Text(label, Modifier.weight(1f)); Switch(checked, onChecked) } }
@Composable private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) { ElevatedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content) } }
@Composable private fun Metric(label: String, value: String, modifier: Modifier) { ElevatedCard(modifier) { Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(value, fontSize = 25.sp, fontWeight = FontWeight.Black); Text(label, fontSize = 11.sp, textAlign = TextAlign.Center) } } }
@Composable private fun WeeklyBars(values: List<Int>) { Row(Modifier.fillMaxWidth().height(90.dp), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.Bottom) { values.forEach { value -> Box(Modifier.width(22.dp).height((12 + value.coerceAtMost(6) * 11).dp).clip(RoundedCornerShape(8.dp)).background(Brand)) } } }
@Composable private fun EmptyState(icon: String, title: String, body: String) { Column(Modifier.fillMaxWidth().padding(vertical = 70.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(icon, fontSize = 44.sp); Text(title, fontSize = 22.sp, fontWeight = FontWeight.Black); Text(body, color = Color.Gray, textAlign = TextAlign.Center) } }

@Composable
private fun Onboarding(onDismiss: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Ink, Color(0xFF294B77)))), contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.padding(28.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text(stringResource(R.string.onboarding_location), color = Color.White.copy(alpha = .7f), fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.onboarding_title), color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Black, lineHeight = 43.sp)
            Text(stringResource(R.string.onboarding_body), color = Color.White.copy(alpha = .82f), fontSize = 17.sp)
            Button(onDismiss, Modifier.fillMaxWidth().height(56.dp).testTag("onboarding_begin")) { Text(stringResource(R.string.begin), fontWeight = FontWeight.Bold) }
            TextButton(onDismiss, Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(R.string.skip), color = Color.White) }
        }
    }
}
