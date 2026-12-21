package org.sorokina.project.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.BufferedSource
import okio.FileSystem
import okio.Path.Companion.toPath

@Serializable
data class Preferences(val teacherId: Int? = null, val useDarkTheme: Boolean? = null)

expect fun appDatabasesDirPath(): String

private class PreferencesSerializer : OkioSerializer<Preferences> {
    override val defaultValue: Preferences
        get() = Preferences()
    override suspend fun readFrom(source: BufferedSource): Preferences =
        Json.decodeFromString<Preferences>(source.readByteString().utf8())
    override suspend fun writeTo(t: Preferences, sink: BufferedSink) {
        sink.write(Json.encodeToString(t).encodeToByteArray())
    }
}

fun createDataStore(filename: String = "preferences.json"): DataStore<Preferences> =
    DataStoreFactory.create(
        OkioStorage(
            FileSystem.SYSTEM,
            PreferencesSerializer(),
            producePath = { (appDatabasesDirPath() + "/" + filename).toPath() },
        )
    )
