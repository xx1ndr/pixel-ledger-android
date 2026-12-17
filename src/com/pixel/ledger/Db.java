package com.pixel.ledger;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

class Db extends SQLiteOpenHelper {
    static final String NAME = "pixel_ledger.db";
    static final int VERSION = 1;

    Db(Context context) {
        super(context, NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE expenses (_id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, amount INTEGER, category TEXT, note TEXT, date TEXT)");
        db.execSQL("CREATE TABLE savings (_id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, amount INTEGER, goal_id INTEGER, note TEXT, date TEXT)");
        db.execSQL("CREATE TABLE goals (_id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, target INTEGER)");
        db.execSQL("CREATE TABLE notes (_id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, body TEXT, pinned INTEGER DEFAULT 0, updated_at INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS expenses");
        db.execSQL("DROP TABLE IF EXISTS savings");
        db.execSQL("DROP TABLE IF EXISTS goals");
        db.execSQL("DROP TABLE IF EXISTS notes");
        onCreate(db);
    }
}
