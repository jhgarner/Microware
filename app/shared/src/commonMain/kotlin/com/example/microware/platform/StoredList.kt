package com.example.microware.platform

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

private val json = Json { ignoreUnknownKeys = true }

/**
 * Items saved together under [key], each as its own record in [field].
 *
 * Records that can't be read, perhaps because a newer version of the app wrote them, are saved
 * back untouched. They reappear once the app can read them.
 */
internal class StoredList<Item, Record>(
    private val key: String,
    private val field: String,
    private val serializer: KSerializer<Record>,
    private val toItem: (Record) -> Item,
    private val toRecord: (Item) -> Record,
    private val read: (key: String) -> String? = AppStorage::read,
    private val write: (key: String, value: String) -> Unit = AppStorage::write,
) {
    private var unreadable = listOf<JsonElement>()

    fun load(): List<Item> {
        val encoded = read(key) ?: return emptyList()
        val records = runCatching { json.parseToJsonElement(encoded).jsonObject[field]?.jsonArray.orEmpty() }
            .getOrElse {
                write("$key.unreadable", encoded)
                return emptyList()
            }
        val results = records.map { record ->
            record to runCatching { toItem(json.decodeFromJsonElement(serializer, record)) }
        }
        unreadable = results.filter { (_, item) -> item.isFailure }.map { (record) -> record }
        return results.mapNotNull { (_, item) -> item.getOrNull() }
    }

    fun save(items: List<Item>) {
        val records = items.map { json.encodeToJsonElement(serializer, toRecord(it)) } + unreadable
        write(key, JsonObject(mapOf(field to JsonArray(records))).toString())
    }
}
