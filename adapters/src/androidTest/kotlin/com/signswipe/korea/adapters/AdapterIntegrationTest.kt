package com.signswipe.korea.adapters

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.signswipe.korea.adapters.content.BundledCardCatalog
import com.signswipe.korea.adapters.storage.RoomStudyStore
import com.signswipe.korea.adapters.storage.SignSwipeDatabase
import com.signswipe.korea.application.ClockPort
import com.signswipe.korea.domain.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class AdapterIntegrationTest {
    private lateinit var database: SignSwipeDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), SignSwipeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After fun tearDown() = database.close()

    @Test
    fun bundledContentIsCompleteAndHasValidAssets() {
        val validation = BundledCardCatalog(ApplicationProvider.getApplicationContext()).validate()
        assertTrue(validation.valid)
        assertEquals(24, validation.cardCount)
        assertTrue(validation.checksum.isNotBlank())
    }

    @Test
    fun answerAndUndoRestoreSessionReviewAndProgress() = runTest {
        val store = RoomStudyStore(database, FixedClock)
        val card = CardId("pharmacy")
        val initial = StudySession("s1", DeckId("safety"), listOf(card), startedAt = Instant.EPOCH)
        store.saveSession(initial)
        val answered = initial.revealUnknown(card).answer(card, AnswerKind.REVIEW, Instant.EPOCH)
        store.commitAnswer(answered, card, true)
        assertEquals("2026-10-22", database.studyDao().reviewEntry(card.value)?.dueDate)
        assertTrue(store.reviewIds().isEmpty())

        store.commitUndo(answered.undo())

        assertTrue(store.reviewIds().isEmpty())
        assertEquals(0, store.session("s1")?.currentIndex)
        assertEquals(0, store.observeProgress().first().learned)
    }
}

private object FixedClock : ClockPort {
    override fun now(): Instant = Instant.EPOCH
    override fun today(): LocalDate = LocalDate.of(2026, 10, 21)
}
