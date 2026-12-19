package com.example.tabletapp.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class DataBaseHelper extends SQLiteOpenHelper {

    public static final String ROOM = "ROOM";
    public static final String ROOMS_TABLE = ROOM + "S_TABLE";   // ROOMS_TABLE
    public static final String COLUMN_ID = "ID";
    public static final String COLUMN_NAME = "NAME";
    public static final String COLUMN_EMAIL = "EMAIL";
    public static final String COLUMN_MANAGER = "MANAGER";
    public static final String COLUMN_AVAILABLE = "AVAILABLE";

    public DataBaseHelper(@Nullable Context context) {
        super(context, "rooms.db", null, 1);
    }

    // Runs once, when the database file is first created
    @Override
    public void onCreate(SQLiteDatabase db) {

        String createTableStatement = "CREATE TABLE " + ROOMS_TABLE + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_NAME + " TEXT, "
                + COLUMN_EMAIL + " TEXT, "
                + COLUMN_MANAGER + " INTEGER, "
                + ROOM + " INTEGER, "
                + COLUMN_AVAILABLE + " INTEGER)";
        db.execSQL(createTableStatement);
    }

    // Runs when the version number in the constructor goes up
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Development only: drop and recreate. A real app would migrate the data.
        db.execSQL("DROP TABLE IF EXISTS " + ROOMS_TABLE);
        onCreate(db);
    }

    // CREATE
    public boolean addOne(RoomModel roomModel) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();

        cv.put(COLUMN_NAME, roomModel.getName());
        cv.put(COLUMN_EMAIL, roomModel.getEmail());
        cv.put(COLUMN_MANAGER, roomModel.getManager());
        cv.put(ROOM, roomModel.getRoom());
        cv.put(COLUMN_AVAILABLE, roomModel.getAvailable());

        long result = db.insert(ROOMS_TABLE, null, cv);
        db.close();
        return result != -1;
    }

    public List<RoomModel> getEveryone() {
        List<RoomModel> returnList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + ROOMS_TABLE, null);

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
                String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME));
                String email = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EMAIL));
                boolean manager = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_MANAGER)) == 1;
                int room = cursor.getInt(cursor.getColumnIndexOrThrow(ROOM));
                boolean available = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_AVAILABLE)) == 1;

                returnList.add(new RoomModel(id, name, email, manager, room, available));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return returnList;
    }

    public boolean updateOne(RoomModel roomModel) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();

        cv.put(COLUMN_NAME, roomModel.getName());
        cv.put(COLUMN_EMAIL, roomModel.getEmail());
        cv.put(COLUMN_MANAGER, roomModel.getManager());
        cv.put(ROOM, roomModel.getRoom());
        cv.put(COLUMN_AVAILABLE, roomModel.getAvailable());

        int rows = db.update(ROOMS_TABLE, cv, COLUMN_ID + " = ?",
                new String[]{String.valueOf(roomModel.getId())});
        db.close();
        return rows > 0;
    }
    public boolean deleteOne(RoomModel roomModel) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(ROOMS_TABLE, COLUMN_ID + " = ?",
                new String[]{String.valueOf(roomModel.getId())});
        db.close();
        return rows > 0;
    }
}