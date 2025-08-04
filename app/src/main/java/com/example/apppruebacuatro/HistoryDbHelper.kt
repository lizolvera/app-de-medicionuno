package com.example.apppruebacuatro

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class HistoryDbHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_VERSION = 3
        private const val DATABASE_NAME = "MeasurementHistory.db"
        const val TABLE_NAME = "history"
        const val COLUMN_ID = "id"
        const val COLUMN_IMAGE_PATH = "image_path"
        const val COLUMN_DISTANCE = "distance"
        const val COLUMN_RESOLUTION = "resolution"
        const val COLUMN_ORIGINAL_RESOLUTION = "original_resolution"
        const val COLUMN_REAL_WIDTH = "real_width"
        const val COLUMN_REAL_HEIGHT = "real_height"
        const val COLUMN_IS_CALIBRATED = "is_calibrated"
        const val COLUMN_AREA = "area"
        const val COLUMN_CALIBRATION_DATE = "calibration_date"
        const val COLUMN_WIDTH_FACTOR = "width_factor"
        const val COLUMN_HEIGHT_FACTOR = "height_factor"
        const val COLUMN_TIMESTAMP = "timestamp"
        const val COLUMN_IS_CIRCLE = "is_circle"
        const val COLUMN_IS_PERFECT_CIRCLE = "is_perfect_circle"
        const val COLUMN_DIAMETER = "diameter"
        const val COLUMN_RADIUS = "radius"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE $TABLE_NAME (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_IMAGE_PATH TEXT NOT NULL,
                $COLUMN_DISTANCE TEXT NOT NULL,
                $COLUMN_RESOLUTION TEXT,
                $COLUMN_ORIGINAL_RESOLUTION TEXT,
                $COLUMN_REAL_WIDTH REAL,
                $COLUMN_REAL_HEIGHT REAL,
                $COLUMN_AREA REAL,
                $COLUMN_IS_CIRCLE INTEGER DEFAULT 0,
                $COLUMN_IS_PERFECT_CIRCLE INTEGER DEFAULT 0,
                $COLUMN_DIAMETER REAL,
                $COLUMN_RADIUS REAL,
                $COLUMN_IS_CALIBRATED INTEGER DEFAULT 0,
                $COLUMN_CALIBRATION_DATE TEXT,
                $COLUMN_WIDTH_FACTOR REAL,
                $COLUMN_HEIGHT_FACTOR REAL,
                $COLUMN_TIMESTAMP LONG NOT NULL
            )
        """.trimIndent()
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN $COLUMN_AREA REAL DEFAULT 0")
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN $COLUMN_IS_CIRCLE INTEGER DEFAULT 0")
            db.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN $COLUMN_IS_PERFECT_CIRCLE INTEGER DEFAULT 0")
            db.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN $COLUMN_DIAMETER REAL")
            db.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN $COLUMN_RADIUS REAL")
        }
    }

    fun addHistoryItem(item: HistoryItem): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_IMAGE_PATH, item.imagePath)
            put(COLUMN_DISTANCE, item.distance)
            put(COLUMN_RESOLUTION, item.resolution)
            put(COLUMN_ORIGINAL_RESOLUTION, item.originalResolution)
            put(COLUMN_REAL_WIDTH, item.realWidth)
            put(COLUMN_REAL_HEIGHT, item.realHeight)
            put(COLUMN_IS_CALIBRATED, if (item.isCalibrated) 1 else 0)
            put(COLUMN_CALIBRATION_DATE, item.calibrationDate)
            put(COLUMN_WIDTH_FACTOR, item.widthFactor)
            put(COLUMN_AREA, item.area)
            put(COLUMN_HEIGHT_FACTOR, item.heightFactor)
            put(COLUMN_TIMESTAMP, item.timestamp)
            put(COLUMN_IS_CIRCLE, if (item.isCircle) 1 else 0)
            put(COLUMN_IS_PERFECT_CIRCLE, if (item.isPerfectCircle) 1 else 0)
            put(COLUMN_DIAMETER, item.diameter)
            put(COLUMN_RADIUS, item.radius)
        }
        val id = db.insert(TABLE_NAME, null, values)
        db.close()
        return id
    }

    fun getAllHistoryItems(): List<HistoryItem> {
        val items = mutableListOf<HistoryItem>()
        val db = this.readableDatabase
        val cursor = db.query(
            TABLE_NAME,
            null, null, null, null, null,
            "$COLUMN_TIMESTAMP DESC"
        )

        with(cursor) {
            while (moveToNext()) {
                items.add(
                    HistoryItem(
                        id = getLong(getColumnIndexOrThrow(COLUMN_ID)),
                        imagePath = getString(getColumnIndexOrThrow(COLUMN_IMAGE_PATH)),
                        distance = getString(getColumnIndexOrThrow(COLUMN_DISTANCE)),
                        resolution = getString(getColumnIndexOrThrow(COLUMN_RESOLUTION)),
                        originalResolution = getString(getColumnIndexOrThrow(COLUMN_ORIGINAL_RESOLUTION)),
                        realWidth = getFloat(getColumnIndexOrThrow(COLUMN_REAL_WIDTH)),
                        realHeight = getFloat(getColumnIndexOrThrow(COLUMN_REAL_HEIGHT)),
                        isCalibrated = getInt(getColumnIndexOrThrow(COLUMN_IS_CALIBRATED)) == 1,
                        area = getFloat(getColumnIndexOrThrow(COLUMN_AREA)),
                        calibrationDate = getString(getColumnIndexOrThrow(COLUMN_CALIBRATION_DATE)),
                        widthFactor = getFloat(getColumnIndexOrThrow(COLUMN_WIDTH_FACTOR)),
                        heightFactor = getFloat(getColumnIndexOrThrow(COLUMN_HEIGHT_FACTOR)),
                        timestamp = getLong(getColumnIndexOrThrow(COLUMN_TIMESTAMP)),
                        isCircle = getInt(getColumnIndexOrThrow(COLUMN_IS_CIRCLE)) == 1,
                        isPerfectCircle = getInt(getColumnIndexOrThrow(COLUMN_IS_PERFECT_CIRCLE)) == 1,
                        diameter = getFloatIfExists(cursor, COLUMN_DIAMETER),
                        radius = getFloatIfExists(cursor, COLUMN_RADIUS)
                    )
                )
            }
            close()
        }
        db.close()
        return items
    }

    @SuppressLint("Range")
    private fun getFloatIfExists(cursor: Cursor, columnName: String): Float? {
        return if (cursor.getColumnIndex(columnName) != -1 && !cursor.isNull(cursor.getColumnIndex(columnName))) {
            cursor.getFloat(cursor.getColumnIndex(columnName))
        } else {
            null
        }
    }
}