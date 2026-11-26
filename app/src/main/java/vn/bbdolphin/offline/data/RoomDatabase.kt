package vn.bbdolphin.offline.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import vn.bbdolphin.offline.domain.BookSummary
import vn.bbdolphin.offline.domain.SentenceInput
import vn.bbdolphin.offline.domain.SentenceRecord
import vn.bbdolphin.offline.domain.StudyLanguage
import vn.bbdolphin.offline.domain.StudySchedule

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "source_path") val sourcePath: String? = null,
    @ColumnInfo(name = "language") val languageTag: String = StudyLanguage.EN.tag,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sentences",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["book_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("book_id")]
)
data class SentenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "book_id") val bookId: Long,
    val ordinal: Int,
    @ColumnInfo(name = "day_number") val dayNumber: Int,
    val text: String,
    val translation: String = ""
)

@Entity(
    tableName = "progress",
    primaryKeys = ["book_id", "day_number"],
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["book_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class DayProgressEntity(
    @ColumnInfo(name = "book_id") val bookId: Long,
    @ColumnInfo(name = "day_number") val dayNumber: Int,
    @ColumnInfo(name = "completed_at") val completedAt: Long = System.currentTimeMillis()
)

data class BookWithStatsRow(
    val id: Long,
    val title: String,
    val languageTag: String,
    val sentenceCount: Int,
    val maxDay: Int
)

@Dao
interface LessonDao {
    @Query(
        """
        SELECT b.id AS id, b.title AS title, b.language AS languageTag,
               COUNT(s.id) AS sentenceCount,
               COALESCE(MAX(s.day_number), 0) AS maxDay
        FROM books b
        LEFT JOIN sentences s ON s.book_id = b.id
        GROUP BY b.id
        ORDER BY b.id ASC
        """
    )
    fun observeBooks(): Flow<List<BookWithStatsRow>>

    @Query(
        """
        SELECT b.id AS id, b.title AS title, b.language AS languageTag,
               COUNT(s.id) AS sentenceCount,
               COALESCE(MAX(s.day_number), 0) AS maxDay
        FROM books b
        LEFT JOIN sentences s ON s.book_id = b.id
        GROUP BY b.id
        ORDER BY b.id ASC
        """
    )
    suspend fun getBooks(): List<BookWithStatsRow>

    @Query("SELECT COUNT(*) FROM books")
    suspend fun countBooks(): Int

    @Query("SELECT * FROM sentences WHERE book_id = :bookId AND day_number = :day ORDER BY ordinal ASC")
    suspend fun getDaySentences(bookId: Long, day: Int): List<SentenceEntity>

    @Query(
        "SELECT * FROM sentences WHERE book_id = :bookId AND day_number BETWEEN :startDay AND :endDay ORDER BY ordinal ASC"
    )
    suspend fun getRangeSentences(bookId: Long, startDay: Int, endDay: Int): List<SentenceEntity>

    @Query("SELECT day_number FROM progress WHERE book_id = :bookId")
    fun observeCompletedDays(bookId: Long): Flow<List<Int>>

    @Query("SELECT day_number FROM progress WHERE book_id = :bookId")
    suspend fun getCompletedDays(bookId: Long): List<Int>

    @Insert
    suspend fun insertBook(book: BookEntity): Long

    @Insert
    suspend fun insertSentences(sentences: List<SentenceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markDayCompleted(progress: DayProgressEntity)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBook(bookId: Long)

    @Transaction
    suspend fun insertBookWithSentences(
        title: String,
        entries: List<SentenceInput>,
        sourcePath: String?,
        language: StudyLanguage
    ): Long {
        val bookId = insertBook(
            BookEntity(
                title = title,
                sourcePath = sourcePath,
                languageTag = language.tag
            )
        )
        val entities = entries.mapIndexed { index, item ->
            SentenceEntity(
                bookId = bookId,
                ordinal = index,
                dayNumber = index / StudySchedule.SENTENCES_PER_DAY + 1,
                text = item.text,
                translation = item.translation
            )
        }
        insertSentences(entities)
        return bookId
    }
}

@Database(
    entities = [BookEntity::class, SentenceEntity::class, DayProgressEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun lessonDao(): LessonDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bbdolphin_lessons.db"
                ).build().also { instance = it }
            }
    }
}

class LessonRepository(private val context: Context) {
    private val dao = AppDatabase.get(context).lessonDao()

    fun observeBooks(): Flow<List<BookSummary>> =
        dao.observeBooks().map { rows ->
            rows.map { row ->
                BookSummary(
                    id = row.id,
                    title = row.title,
                    sentenceCount = row.sentenceCount,
                    dayCount = maxOf(row.maxDay, (row.sentenceCount + StudySchedule.SENTENCES_PER_DAY - 1) / StudySchedule.SENTENCES_PER_DAY),
                    language = StudyLanguage.fromTag(row.languageTag)
                )
            }
        }

    fun observeCompletedDays(bookId: Long): Flow<Set<Int>> =
        dao.observeCompletedDays(bookId).map { it.toSet() }

    suspend fun getBookById(bookId: Long): BookSummary? = withContext(Dispatchers.IO) {
        dao.getBooks().firstOrNull { it.id == bookId }?.let { row ->
            BookSummary(
                id = row.id,
                title = row.title,
                sentenceCount = row.sentenceCount,
                dayCount = maxOf(row.maxDay, (row.sentenceCount + StudySchedule.SENTENCES_PER_DAY - 1) / StudySchedule.SENTENCES_PER_DAY),
                language = StudyLanguage.fromTag(row.languageTag)
            )
        }
    }

    suspend fun getSentencesForSlot(bookId: Long, startDay: Int, endDay: Int): List<SentenceRecord> =
        withContext(Dispatchers.IO) {
            val rows = if (startDay == endDay) {
                dao.getDaySentences(bookId, startDay)
            } else {
                dao.getRangeSentences(bookId, startDay, endDay)
            }
            rows.map {
                SentenceRecord(
                    id = it.id,
                    bookId = it.bookId,
                    ordinal = it.ordinal,
                    dayNumber = it.dayNumber,
                    text = it.text,
                    translation = it.translation
                )
            }
        }

    suspend fun markDayCompleted(bookId: Long, dayNumber: Int) = withContext(Dispatchers.IO) {
        dao.markDayCompleted(DayProgressEntity(bookId = bookId, dayNumber = dayNumber))
    }

    suspend fun addBook(
        title: String,
        entries: List<SentenceInput>,
        sourcePath: String? = null,
        language: StudyLanguage = StudyLanguage.EN
    ): Long = withContext(Dispatchers.IO) {
        dao.insertBookWithSentences(title, entries, sourcePath, language)
    }

    suspend fun deleteBook(bookId: Long) = withContext(Dispatchers.IO) {
        dao.deleteBook(bookId)
    }

    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.countBooks() > 0) return@withContext
        val raw = context.assets.open("lessons.json").bufferedReader().use { it.readText() }
        val booksArray = JSONArray(raw)
        for (i in 0 until booksArray.length()) {
            val obj = booksArray.getJSONObject(i)
            val title = obj.getString("title")
            val sentencesArray = obj.getJSONArray("sentences")
            val entries = ArrayList<SentenceInput>(sentencesArray.length())
            for (j in 0 until sentencesArray.length()) {
                val item = sentencesArray.getJSONObject(j)
                entries.add(
                    SentenceInput(
                        text = item.getString("en"),
                        translation = item.optString("vi", "")
                    )
                )
            }
            if (entries.isNotEmpty()) {
                dao.insertBookWithSentences(title, entries, null, StudyLanguage.EN)
            }
        }
    }
}
