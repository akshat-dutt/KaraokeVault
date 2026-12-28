package com.karaokevault.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "tracks", indices = [Index("videoId", unique = true)])
data class KaraokeTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val videoId: String, val url: String = watchUrl(videoId), val title: String,
    val singer: String = "", val movie: String = "", val tags: List<String> = emptyList(),
    val startSeconds: Int = 0, val notes: String = "", val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
fun watchUrl(id: String) = "https://www.youtube.com/watch?v=$id"

class TagsConverter {
    @TypeConverter fun write(tags: List<String>): String = JSONArray(tags).toString()
    @TypeConverter fun read(s: String): List<String> = JSONArray(s).let { a -> List(a.length()) { a.getString(it) } }
}

@Dao interface KaraokeDao {
    @Query("SELECT * FROM tracks ORDER BY createdAt DESC") fun observe(): Flow<List<KaraokeTrackEntity>>
    @Query("SELECT * FROM tracks ORDER BY createdAt DESC") suspend fun all(): List<KaraokeTrackEntity>
    @Query("SELECT * FROM tracks WHERE videoId = :videoId") suspend fun find(videoId: String): KaraokeTrackEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(t: KaraokeTrackEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(t: List<KaraokeTrackEntity>): List<Long>
    @Delete suspend fun delete(t: KaraokeTrackEntity)
}

@Database(entities = [KaraokeTrackEntity::class], version = 1, exportSchema = false)
@TypeConverters(TagsConverter::class)
abstract class KaraokeDatabase : RoomDatabase() {
    abstract fun dao(): KaraokeDao
    companion object {
        @Volatile private var db: KaraokeDatabase? = null
        fun dao(c: Context) = (db ?: synchronized(this) {
            db ?: Room.databaseBuilder(c.applicationContext, KaraokeDatabase::class.java, "vault.db").build().also { db = it }
        }).dao()
    }
}

object JsonBackup {
    fun export(tracks: List<KaraokeTrackEntity>): String = JSONArray(tracks.map {
        JSONObject().put("videoId", it.videoId).put("url", it.url).put("title", it.title)
            .put("singer", it.singer).put("movie", it.movie).put("tags", JSONArray(it.tags))
            .put("startSeconds", it.startSeconds).put("notes", it.notes).put("isFavorite", it.isFavorite)
    }).toString(2)

    /** Invalid entries are skipped. createdAt keeps the file's order. */
    fun parse(text: String): List<KaraokeTrackEntity> {
        val a = JSONArray(text); val now = System.currentTimeMillis()
        return (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val id = YouTube.videoId(o.optString("videoId")) ?: YouTube.videoId(o.optString("url")) ?: return@mapNotNull null
            val title = o.optString("title").ifBlank { return@mapNotNull null }
            val tags = o.optJSONArray("tags")
            KaraokeTrackEntity(
                videoId = id, title = title, singer = o.optString("singer"), movie = o.optString("movie"),
                tags = List(tags?.length() ?: 0) { tags!!.getString(it) },
                startSeconds = o.optInt("startSeconds").coerceAtLeast(0), notes = o.optString("notes"),
                isFavorite = o.optBoolean("isFavorite"), createdAt = now - i
            )
        }
    }
}
