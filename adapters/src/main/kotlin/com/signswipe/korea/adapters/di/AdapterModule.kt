package com.signswipe.korea.adapters.di

import android.content.Context
import androidx.room.Room
import com.signswipe.korea.adapters.content.BundledCardCatalog
import com.signswipe.korea.adapters.platform.*
import com.signswipe.korea.adapters.settings.DataStoreSettings
import com.signswipe.korea.adapters.storage.RoomStudyStore
import com.signswipe.korea.adapters.storage.SignSwipeDatabase
import com.signswipe.korea.adapters.storage.MIGRATION_1_2
import com.signswipe.korea.application.*
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AdapterBindings {
    @Binds abstract fun catalog(value: BundledCardCatalog): CardCatalogPort
    @Binds abstract fun store(value: RoomStudyStore): StudyStorePort
    @Binds abstract fun settings(value: DataStoreSettings): SettingsPort
    @Binds abstract fun audio(value: Media3AudioPlayer): AudioPlayerPort
    @Binds abstract fun clock(value: SystemClockAdapter): ClockPort
    @Binds abstract fun randomizer(value: KotlinRandomizer): RandomizerPort
    @Binds abstract fun ocr(value: MlKitKoreanOcr): OcrPort
    @Binds abstract fun auth(value: LocalAuthAdapter): AuthPort
    @Binds abstract fun sync(value: LocalSyncAdapter): SyncPort
    @Binds abstract fun contentUpdate(value: BundledContentUpdateAdapter): ContentUpdatePort
    @Binds abstract fun flags(value: SafeFeatureFlags): FeatureFlagPort
    @Binds abstract fun events(value: PrivacyFirstEventTracker): EventTrackerPort
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): SignSwipeDatabase =
        Room.databaseBuilder(context, SignSwipeDatabase::class.java, "signswipe.db")
            .addMigrations(MIGRATION_1_2)
            .build()
}

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {
    @Provides
    fun studyService(
        catalog: CardCatalogPort,
        store: StudyStorePort,
        clock: ClockPort,
        randomizer: RandomizerPort,
        events: EventTrackerPort,
    ) = StudyService(catalog, store, clock, randomizer, events)

    @Provides fun observeHome(catalog: CardCatalogPort, store: StudyStorePort) = ObserveHome(catalog, store)
    @Provides fun playPronunciation(catalog: CardCatalogPort, player: AudioPlayerPort) = PlayPronunciation(catalog, player)
    @Provides fun resetLocalData(store: StudyStorePort, settings: SettingsPort) = ResetLocalData(store, settings)
}
