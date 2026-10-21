package com.signswipe.korea.adapters.content

import android.content.Context
import com.signswipe.korea.application.CardCatalogPort
import com.signswipe.korea.domain.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BundledCardCatalog @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : CardCatalogPort {
    private val catalog: CatalogData by lazy { loadCatalog() }

    override suspend fun cards(deckId: DeckId, locale: LocaleTag): List<SignCard> = withContext(Dispatchers.IO) {
        val deck = catalog.decks.firstOrNull { it.id == deckId } ?: return@withContext emptyList()
        deck.cardIds.mapNotNull { id -> catalog.cards[id]?.localized(locale) }
    }

    override suspend fun card(id: CardId, locale: LocaleTag): SignCard? = withContext(Dispatchers.IO) {
        catalog.cards[id]?.localized(locale)
    }

    override suspend fun decks(locale: LocaleTag): List<Deck> = catalog.decks

    fun validate(): ContentValidation {
        val referenced = catalog.decks.flatMap { it.cardIds }.toSet()
        val missingReferences = referenced - catalog.cards.keys
        val missingAssets = catalog.cards.values.flatMap { raw ->
            listOf(raw.image, raw.audio).filterNot { assetExists(it) }
        }
        val missingLocales = catalog.cards.values.filter { "en" !in it.localized || "ja" !in it.localized }.map { it.id.value }
        return ContentValidation(
            valid = missingReferences.isEmpty() && missingAssets.isEmpty() && missingLocales.isEmpty() && catalog.cards.size == 24,
            cardCount = catalog.cards.size,
            missingReferences = missingReferences.map { it.value },
            missingAssets = missingAssets,
            missingLocales = missingLocales,
            checksum = checksum(context.assets.open("content.json").readBytes()),
        )
    }

    private fun loadCatalog(): CatalogData {
        val root = Json.parseToJsonElement(context.assets.open("content.json").bufferedReader().use { it.readText() }).jsonObject
        val deckElements = root.getValue("decks").jsonArray
        val cardsById = root.getValue("cards").jsonArray.associate { element ->
            val value = element.jsonObject
            val id = CardId(value.string("id"))
            id to RawCard(
                id = id,
                korean = value.string("ko"),
                roman = value.string("roman"),
                exampleKorean = value.string("exampleKo"),
                image = value.string("image"),
                audio = value.string("audio"),
                localized = mapOf("en" to value.localized("en"), "ja" to value.localized("ja")),
            )
        }
        val decks = deckElements.map { element ->
            val value = element.jsonObject
            Deck(DeckId(value.string("id")), value.string("titleKey"), value.getValue("cards").jsonArray.map { CardId(it.jsonPrimitive.content) })
        }
        val deckMembership = decks.flatMap { deck -> deck.cardIds.map { it to deck.id } }.groupBy({ it.first }, { it.second })
        return CatalogData(decks, cardsById.mapValues { (id, card) -> card.copy(deckIds = deckMembership[id].orEmpty().toSet()) })
    }

    private fun assetExists(path: String): Boolean = runCatching { context.assets.open(path).use { it.read() } }.isSuccess

    private fun checksum(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it) }

    private fun JsonObject.string(key: String) = getValue(key).jsonPrimitive.content
    private fun JsonObject.localized(key: String): LocalizedContent {
        val value = getValue(key).jsonObject
        val locale = LocaleTag(key)
        return LocalizedContent(
            locale = locale,
            meaning = value.string("meaning"),
            breakdown = value.string("breakdown"),
            usageTip = value.string("tip"),
            exampleTranslation = value.string("example"),
            culturalNote = value["culturalNote"]?.jsonPrimitive?.content.orEmpty(),
            approved = true,
        )
    }
}

data class ContentValidation(
    val valid: Boolean,
    val cardCount: Int,
    val missingReferences: List<String>,
    val missingAssets: List<String>,
    val missingLocales: List<String>,
    val checksum: String,
)

private data class CatalogData(val decks: List<Deck>, val cards: Map<CardId, RawCard>)

private data class RawCard(
    val id: CardId,
    val korean: String,
    val roman: String,
    val exampleKorean: String,
    val image: String,
    val audio: String,
    val localized: Map<String, LocalizedContent>,
    val deckIds: Set<DeckId> = emptySet(),
) {
    fun localized(locale: LocaleTag): SignCard {
        val approved = localized[locale.value]?.takeIf { it.approved } ?: localized.getValue("en")
        return SignCard(
            id = id,
            korean = korean,
            romanization = roman,
            exampleKorean = exampleKorean,
            deckIds = deckIds,
            imageAsset = image,
            audioAsset = audio,
            localized = mapOf(locale to approved, LocaleTag("en") to localized.getValue("en")),
        )
    }
}
