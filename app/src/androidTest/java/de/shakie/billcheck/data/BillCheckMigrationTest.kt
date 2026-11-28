package de.shakie.billcheck.data

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class BillCheckMigrationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    @After
    fun cleanDatabase() {
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun migration4To5AddsCompletenessAndScopesReceiptUniquenessPerReconciliation() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DATABASE_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) = createVersion4Schema(db)
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        helper.writableDatabase.apply {
            execSQL("INSERT INTO trips VALUES ('trip',0,'Trip','EGP','55.5','FIXED',0,'EUR',0,'ORIGINAL',0)")
            execSQL("INSERT INTO receipts VALUES ('receipt','trip',0,'Sultana','5512',31332,'EGP','55.5',0,0,'EUR',NULL,'CONFIRMED',0)")
            execSQL("INSERT INTO reconciliations VALUES ('r1','trip','Interim',NULL,0,NULL,NULL)")
            execSQL("INSERT INTO reconciliations VALUES ('r2','trip','Final',NULL,1,NULL,NULL)")
            execSQL("INSERT INTO statement_lines VALUES ('l1','r1',0,'Sultana','0015512',31332,'EGP','NOT_FOUND',0,NULL,NULL,NULL)")
            execSQL("INSERT INTO statement_lines VALUES ('l2','r2',0,'Sultana','0015512',31332,'EGP','NOT_FOUND',0,NULL,NULL,NULL)")

            BillCheckDatabase.MIGRATION_4_5.migrate(this)
            execSQL("INSERT INTO receipt_matches VALUES ('l1','receipt',0)")
            execSQL("INSERT INTO receipt_matches VALUES ('l2','receipt',0)")
            query("SELECT COUNT(*) FROM receipt_matches WHERE receiptId='receipt'").use { cursor ->
                cursor.moveToFirst()
                assertEquals(2, cursor.getInt(0))
            }
            query("SELECT dateAmbiguous FROM statement_lines WHERE id='l1'").use { cursor ->
                cursor.moveToFirst()
                assertEquals(0, cursor.getInt(0))
            }
            version = 5
        }
        helper.close()

    }

    @Test
    fun version5DatabaseMigratesLosslesslyToBatchCapableGenericCurrencySchema() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DATABASE_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        createVersion4Schema(db)
                        BillCheckDatabase.MIGRATION_4_5.migrate(db)
                    }

                    override fun onUpgrade(
                        db: SupportSQLiteDatabase,
                        oldVersion: Int,
                        newVersion: Int,
                    ) = Unit
                })
                .build(),
        )
        helper.writableDatabase.apply {
            execSQL(
                "INSERT INTO trips VALUES ('legacy',0,'Legacy','EGP','55.5','FIXED',0,'EUR',0,'ORIGINAL',0)",
            )
            execSQL(
                "INSERT INTO receipts VALUES (" +
                    "'receipt','legacy',1234,'Sultana','5595',15595,'EGP','55.5',281,0,'EUR'," +
                    "'content://receipt','CONFIRMED',5678)",
            )
            execSQL("INSERT INTO receipt_items VALUES ('item','receipt',0,'Cola',12500,'EGP')")
        }
        helper.close()

        val roomDatabase = Room.databaseBuilder(context, BillCheckDatabase::class.java, DATABASE_NAME)
            .addMigrations(
                BillCheckDatabase.MIGRATION_5_6,
                BillCheckDatabase.MIGRATION_6_7,
                BillCheckDatabase.MIGRATION_7_8,
                BillCheckDatabase.MIGRATION_8_9,
            )
            .build()
        roomDatabase.openHelper.writableDatabase.apply {
            query("SELECT COUNT(*) FROM trips").use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
            }
            query(
                "SELECT amountMinor,currencyCode,exchangeRateSnapshot,exactHomeMinor,imageUri " +
                    "FROM receipts WHERE id='receipt'",
            ).use { cursor ->
                cursor.moveToFirst()
                assertEquals(15595, cursor.getInt(0))
                assertEquals("EGP", cursor.getString(1))
                assertEquals("55.5", cursor.getString(2))
                assertEquals(281, cursor.getInt(3))
                assertEquals("content://receipt", cursor.getString(4))
            }
            query("SELECT currencyCode,isDefault FROM trip_currencies ORDER BY currencyCode").use { cursor ->
                cursor.moveToFirst()
                assertEquals("EGP", cursor.getString(0))
                assertEquals(1, cursor.getInt(1))
                cursor.moveToNext()
                assertEquals("EUR", cursor.getString(0))
            }
            query("SELECT name FROM receipt_items WHERE id='item'").use { cursor ->
                cursor.moveToFirst()
                assertEquals("Cola", cursor.getString(0))
            }
            query("SELECT COUNT(*) FROM batch_receipt_imports").use { cursor ->
                cursor.moveToFirst()
                assertEquals(0, cursor.getInt(0))
            }
        }
        roomDatabase.close()
    }

    @Test
    fun migration7To8KeepsOldestReconciliationAssignmentAndRestoresGlobalUniqueness() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DATABASE_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                    override fun onCreate(db: SupportSQLiteDatabase) = createVersion7MatchSchema(db)
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        helper.writableDatabase.apply {
            execSQL("INSERT INTO reconciliations VALUES ('interim','trip','Interim',NULL,10,NULL,NULL,NULL,NULL)")
            execSQL("INSERT INTO reconciliations VALUES ('final','trip','Final',NULL,20,'stale',99,NULL,NULL)")
            execSQL("INSERT INTO statement_lines VALUES ('interim-line','interim','CORRECT',0,NULL,NULL,NULL)")
            execSQL("INSERT INTO statement_lines VALUES ('final-line','final','CORRECT',0,'receipt',95,'old')")
            execSQL("INSERT INTO receipt_matches VALUES ('interim-line','receipt',0)")
            execSQL("INSERT INTO receipt_matches VALUES ('final-line','receipt',0)")

            BillCheckDatabase.MIGRATION_7_8.migrate(this)

            query("SELECT statementLineId FROM receipt_matches WHERE receiptId='receipt'").use { cursor ->
                assertEquals(1, cursor.count)
                cursor.moveToFirst()
                assertEquals("interim-line", cursor.getString(0))
            }
            query("SELECT status,aiSuggestedReceiptId FROM statement_lines WHERE id='final-line'").use { cursor ->
                cursor.moveToFirst()
                assertEquals("NOT_FOUND", cursor.getString(0))
                assertEquals(null, cursor.getString(1))
            }
            query("SELECT analysisSummary,analysisUpdatedAt FROM reconciliations WHERE id='final'").use { cursor ->
                cursor.moveToFirst()
                assertEquals(null, cursor.getString(0))
                assertEquals(true, cursor.isNull(1))
            }
            query("PRAGMA index_list('receipt_matches')").use { cursor ->
                val nameColumn = cursor.getColumnIndexOrThrow("name")
                val uniqueColumn = cursor.getColumnIndexOrThrow("unique")
                var uniqueReceiptIndex = false
                while (cursor.moveToNext()) {
                    if (cursor.getString(nameColumn) == "index_receipt_matches_receiptId") {
                        uniqueReceiptIndex = cursor.getInt(uniqueColumn) == 1
                    }
                }
                assertEquals(true, uniqueReceiptIndex)
            }
            version = 8
        }
        helper.close()
    }

    @Test
    fun migration8To9FreezesReceiptTimesAndRestoresStatementDays() {
        val cairo = ZoneId.of("Africa/Cairo")
        val berlin = ZoneId.of("Europe/Berlin")
        // Entered in Cairo: a receipt at 19:42 and a statement line dated 10 August 2026.
        val receiptInstant = LocalDateTime.of(2026, 8, 10, 19, 42).atZone(cairo).toInstant().toEpochMilli()
        val lineInstant = LocalDate.of(2026, 8, 10).atStartOfDay(cairo).toInstant().toEpochMilli()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DATABASE_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE receipts (id TEXT NOT NULL PRIMARY KEY, occurredAt INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE statement_lines (id TEXT NOT NULL PRIMARY KEY, occurredOn INTEGER)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        helper.writableDatabase.apply {
            execSQL("INSERT INTO receipts VALUES ('receipt', $receiptInstant)")
            execSQL("INSERT INTO statement_lines VALUES ('line', $lineInstant)")
            execSQL("INSERT INTO statement_lines VALUES ('undated', NULL)")

            // The update runs at home, one hour behind Cairo.
            BillCheckDatabase.migrateDatesToWallClock(this, berlin)

            query("SELECT occurredAt FROM receipts WHERE id='receipt'").use { cursor ->
                cursor.moveToFirst()
                // The receipt keeps what the old version showed in Berlin: 18:42.
                assertEquals(
                    LocalDateTime.of(2026, 8, 10, 18, 42).toInstant(ZoneOffset.UTC).toEpochMilli(),
                    cursor.getLong(0),
                )
            }
            query("SELECT occurredOn FROM statement_lines WHERE id='line'").use { cursor ->
                cursor.moveToFirst()
                // Shown as 9 August 23:00 in Berlin before; the printed day is restored.
                assertEquals(
                    LocalDate.of(2026, 8, 10).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
                    cursor.getLong(0),
                )
            }
            query("SELECT occurredOn FROM statement_lines WHERE id='undated'").use { cursor ->
                cursor.moveToFirst()
                assertEquals(true, cursor.isNull(0))
            }
        }
        helper.close()
    }

    private fun createVersion4Schema(db: SupportSQLiteDatabase) {
        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("CREATE TABLE trips (id TEXT NOT NULL PRIMARY KEY, sortPosition INTEGER NOT NULL, name TEXT NOT NULL, foreignCurrencyCode TEXT NOT NULL, defaultExchangeRate TEXT NOT NULL, exchangeRateMode TEXT NOT NULL, defaultTipMinor INTEGER NOT NULL, defaultTipCurrencyCode TEXT NOT NULL, defaultTipSelected INTEGER NOT NULL, imageStorageMode TEXT NOT NULL, createdAt INTEGER NOT NULL)")
        db.execSQL("CREATE UNIQUE INDEX index_trips_sortPosition ON trips(sortPosition)")
        db.execSQL("CREATE TABLE receipts (id TEXT NOT NULL PRIMARY KEY, tripId TEXT NOT NULL, occurredAt INTEGER NOT NULL, location TEXT NOT NULL, checkNumber TEXT NOT NULL, foreignAmountMinor INTEGER NOT NULL, foreignCurrencyCode TEXT NOT NULL, exchangeRate TEXT NOT NULL, exactEuroCents INTEGER NOT NULL, tipMinor INTEGER NOT NULL, tipCurrencyCode TEXT NOT NULL, imageUri TEXT, reviewState TEXT NOT NULL, createdAt INTEGER NOT NULL, FOREIGN KEY(tripId) REFERENCES trips(id) ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX index_receipts_tripId ON receipts(tripId)")
        db.execSQL("CREATE INDEX index_receipts_tripId_checkNumber ON receipts(tripId,checkNumber)")
        db.execSQL("CREATE TABLE receipt_items (id TEXT NOT NULL PRIMARY KEY, receiptId TEXT NOT NULL, sortPosition INTEGER NOT NULL, name TEXT NOT NULL, amountMinor INTEGER NOT NULL, currencyCode TEXT NOT NULL, FOREIGN KEY(receiptId) REFERENCES receipts(id) ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX index_receipt_items_receiptId ON receipt_items(receiptId)")
        db.execSQL("CREATE TABLE reconciliations (id TEXT NOT NULL PRIMARY KEY, tripId TEXT NOT NULL, title TEXT NOT NULL, statementImageUri TEXT, createdAt INTEGER NOT NULL, analysisSummary TEXT, analysisUpdatedAt INTEGER, FOREIGN KEY(tripId) REFERENCES trips(id) ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX index_reconciliations_tripId ON reconciliations(tripId)")
        db.execSQL("CREATE TABLE statement_lines (id TEXT NOT NULL PRIMARY KEY, reconciliationId TEXT NOT NULL, occurredOn INTEGER, description TEXT NOT NULL, checkNumber TEXT NOT NULL, amountMinor INTEGER NOT NULL, currencyCode TEXT NOT NULL, status TEXT NOT NULL, acceptedWithoutReceipt INTEGER NOT NULL, aiSuggestedReceiptId TEXT, aiConfidence INTEGER, aiReason TEXT, FOREIGN KEY(reconciliationId) REFERENCES reconciliations(id) ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX index_statement_lines_reconciliationId ON statement_lines(reconciliationId)")
        db.execSQL("CREATE TABLE receipt_matches (statementLineId TEXT NOT NULL, receiptId TEXT NOT NULL, matchedManually INTEGER NOT NULL, PRIMARY KEY(statementLineId,receiptId), FOREIGN KEY(statementLineId) REFERENCES statement_lines(id) ON DELETE CASCADE, FOREIGN KEY(receiptId) REFERENCES receipts(id) ON DELETE CASCADE)")
        db.execSQL("CREATE UNIQUE INDEX index_receipt_matches_statementLineId ON receipt_matches(statementLineId)")
        db.execSQL("CREATE UNIQUE INDEX index_receipt_matches_receiptId ON receipt_matches(receiptId)")
    }

    private fun createVersion7MatchSchema(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE reconciliations (" +
                "id TEXT NOT NULL PRIMARY KEY, tripId TEXT NOT NULL, title TEXT NOT NULL, " +
                "statementImageUri TEXT, createdAt INTEGER NOT NULL, analysisSummary TEXT, " +
                "analysisUpdatedAt INTEGER, declaredTotalMinor INTEGER, declaredTotalCurrencyCode TEXT)",
        )
        db.execSQL(
            "CREATE TABLE statement_lines (" +
                "id TEXT NOT NULL PRIMARY KEY, reconciliationId TEXT NOT NULL, " +
                "status TEXT NOT NULL, acceptedWithoutReceipt INTEGER NOT NULL, " +
                "aiSuggestedReceiptId TEXT, aiConfidence INTEGER, aiReason TEXT)",
        )
        db.execSQL(
            "CREATE TABLE receipt_matches (" +
                "statementLineId TEXT NOT NULL, receiptId TEXT NOT NULL, matchedManually INTEGER NOT NULL, " +
                "PRIMARY KEY(statementLineId, receiptId))",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX index_receipt_matches_statementLineId " +
                "ON receipt_matches(statementLineId)",
        )
        db.execSQL("CREATE INDEX index_receipt_matches_receiptId ON receipt_matches(receiptId)")
    }

    private companion object {
        const val DATABASE_NAME = "migration-test"
    }
}
