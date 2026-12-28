package com.pixel.ledger;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

class Db extends SQLiteOpenHelper {
    static final String NAME = "pixel_ledger.db";
    static final int VERSION = 2;

    Db(Context context) {
        super(context, NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE expenses (_id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, amount INTEGER, category TEXT, note TEXT, date TEXT)");
        db.execSQL("CREATE TABLE incomes (_id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, amount INTEGER, category TEXT, note TEXT, date TEXT)");
        db.execSQL("CREATE TABLE savings (_id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, amount INTEGER, goal_id INTEGER, note TEXT, date TEXT)");
        db.execSQL("CREATE TABLE goals (_id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, target INTEGER)");
        db.execSQL("CREATE TABLE notes (_id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, body TEXT, pinned INTEGER DEFAULT 0, updated_at INTEGER)");
        createIndexes(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Never drop existing tables: versions 1.x users keep all their data.
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS incomes (_id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, amount INTEGER, category TEXT, note TEXT, date TEXT)");
        }
        createIndexes(db);
    }

    @Override
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Keep data intact if an older APK is installed over this one.
    }

    private void createIndexes(SQLiteDatabase db) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_expenses_date ON expenses(date)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_incomes_date ON incomes(date)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_savings_date ON savings(date)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_savings_goal ON savings(goal_id)");
    }
}
