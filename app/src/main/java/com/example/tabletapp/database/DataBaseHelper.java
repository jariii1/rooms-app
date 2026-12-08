package com.example.tabletapp.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

public class DataBaseHelper extends SQLiteOpenHelper {
    public static final String ROOM = "ROOM";
    public static final String ROOMS_TABLE = ROOM + "S_TABLE";
    public static final String COLUMN_NAME = "NAME";
    public static final String COLUMN_EMAIL = "EMAIL";
    public static final String COLUMN_MANAGER = "MANAGER";
    public static final String COLUMN_AVAILABLE = "AVAILABLE";

    public DataBaseHelper(@Nullable Context context){
        super(context,"rooms.db", null, 1);
    }

    //called first time db is called, this should create a database
    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableStatement = "CREATE TABLE " + ROOMS_TABLE + " (ID INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_NAME + " TEXT, "
                + COLUMN_EMAIL + " TEXT, "
                + COLUMN_MANAGER + " INTEGER, "
                + ROOM + " INTEGER, "
                + COLUMN_AVAILABLE + " INTEGER)";
        db.execSQL(createTableStatement);
    }
    //called when db changes, prevents previous changes from crashing app
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

    }

    public boolean addOne(RoomModel roomModel) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();

        cv.put(COLUMN_NAME, roomModel.getName());
        cv.put(COLUMN_EMAIL, roomModel.getEmail());
        cv.put(COLUMN_MANAGER, roomModel.getManager());
        cv.put(COLUMN_AVAILABLE, roomModel.getAvailable());

        long result = db.insert(ROOMS_TABLE, null, cv);
        db.close();
        return result != -1;
    }

}
