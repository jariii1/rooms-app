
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

    private static final String DB_NAME = "rooms.db";
    private static final int DB_VERSION = 4;

    // Return codes from createBooking()
    public static final long BOOKING_CLASH = -1;
    public static final long BOOKING_FAILED = -2;
    public static final long BOOKING_INVALID = -3;

    // Rooms table
    public static final String ROOMS_TABLE = "rooms";
    public static final String COL_ROOM_ID = "id";
    public static final String COL_ROOM_NAME = "name";
    public static final String COL_ROOM_TYPE = "type";
    public static final String COL_ROOM_CAPACITY = "capacity";
    public static final String COL_ROOM_AVAILABLE = "available";

    // Bookings table
    public static final String BOOKINGS_TABLE = "bookings";
    public static final String COL_BOOKING_ID = "id";
    public static final String COL_BOOKING_ROOM_ID = "room_id";
    public static final String COL_BOOKING_USERNAME = "username";
    public static final String COL_BOOKING_DATE = "booking_date";
    public static final String COL_BOOKING_START = "start_time";
    public static final String COL_BOOKING_END = "end_time";
    public static final String COL_BOOKING_STATUS = "status";
    public static final String COL_BOOKING_CANCEL_REASON = "cancel_reason";

    private static final int CAPACITY_MEETING = 10;
    private static final int CAPACITY_SEMINAR = 30;

    public DataBaseHelper(@Nullable Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // Creates the database tables.
    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE " + ROOMS_TABLE + " ("
                + COL_ROOM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_ROOM_NAME + " TEXT NOT NULL, "
                + COL_ROOM_TYPE + " TEXT NOT NULL CHECK ("
                + COL_ROOM_TYPE + " IN ('MEETING','SEMINAR')), "
                + COL_ROOM_CAPACITY + " INTEGER NOT NULL, "
                + COL_ROOM_AVAILABLE + " INTEGER NOT NULL DEFAULT 1 CHECK ("
                + COL_ROOM_AVAILABLE + " IN (0,1)))");

        db.execSQL("CREATE TABLE " + BOOKINGS_TABLE + " ("
                + COL_BOOKING_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_BOOKING_ROOM_ID + " INTEGER NOT NULL, "
                + COL_BOOKING_USERNAME + " TEXT NOT NULL, "
                + COL_BOOKING_DATE + " TEXT NOT NULL, "
                + COL_BOOKING_START + " TEXT NOT NULL, "
                + COL_BOOKING_END + " TEXT NOT NULL, "
                + COL_BOOKING_STATUS + " TEXT NOT NULL CHECK (" + COL_BOOKING_STATUS
                + " IN ('PENDING','APPROVED','CANCEL_REQUESTED','REJECTED','CANCELLED')), "
                + COL_BOOKING_CANCEL_REASON + " TEXT, "
                + "FOREIGN KEY (" + COL_BOOKING_ROOM_ID + ") REFERENCES "
                + ROOMS_TABLE + "(" + COL_ROOM_ID + "))");

        seedRooms(db);
    }

    // Adds the availability column when upgrading an existing database.
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + ROOMS_TABLE
                    + " ADD COLUMN " + COL_ROOM_AVAILABLE
                    + " INTEGER NOT NULL DEFAULT 1 CHECK ("
                    + COL_ROOM_AVAILABLE + " IN (0,1))");
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE " + BOOKINGS_TABLE
                    + " ADD COLUMN " + COL_BOOKING_CANCEL_REASON + " TEXT");
        }
    }

    // Enables foreign key checks.
    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        db.execSQL("PRAGMA foreign_keys = ON");
    }

    // Adds the five meeting rooms and two seminar rooms.
    private void seedRooms(SQLiteDatabase db) {

        for (int i = 1; i <= 5; i++) {
            insertRoomRow(db, "Meeting Room " + i,
                    "MEETING", CAPACITY_MEETING);
        }

        insertRoomRow(db, "Seminar Room 1",
                "SEMINAR", CAPACITY_SEMINAR);

        insertRoomRow(db, "Seminar Room 2",
                "SEMINAR", CAPACITY_SEMINAR);
    }

    private void insertRoomRow(SQLiteDatabase db, String name,
                               String type, int capacity) {

        ContentValues cv = new ContentValues();

        cv.put(COL_ROOM_NAME, name);
        cv.put(COL_ROOM_TYPE, type);
        cv.put(COL_ROOM_CAPACITY, capacity);
        cv.put(COL_ROOM_AVAILABLE, 1);

        db.insert(ROOMS_TABLE, null, cv);
    }


    // Creates a room.
    public long insertRoom(RoomModel room) {

        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();

        cv.put(COL_ROOM_NAME, room.getName());
        cv.put(COL_ROOM_TYPE, room.getType());
        cv.put(COL_ROOM_CAPACITY, room.getCapacity());
        cv.put(COL_ROOM_AVAILABLE, room.getAvailable() ? 1 : 0);

        return db.insert(ROOMS_TABLE, null, cv);
    }

    // Reads every room, sorted by name.
    public List<RoomModel> getAllRooms() {

        List<RoomModel> rooms = new ArrayList<>();

        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM " + ROOMS_TABLE
                        + " ORDER BY " + COL_ROOM_NAME,
                null);

        try {
            while (c.moveToNext()) {
                rooms.add(readRoom(c));
            }
        } finally {
            c.close();
        }

        return rooms;
    }

    // Reads rooms available for a particular date and time.
    public List<RoomModel> getAvailableRooms(String date,
                                             String startTime,
                                             String endTime) {

        List<RoomModel> rooms = new ArrayList<>();

        String sql = "SELECT * FROM " + ROOMS_TABLE
                + " WHERE " + COL_ROOM_AVAILABLE + " = 1"
                + " AND " + COL_ROOM_ID + " NOT IN ("
                + "SELECT " + COL_BOOKING_ROOM_ID
                + " FROM " + BOOKINGS_TABLE
                + " WHERE " + COL_BOOKING_DATE + " = ?"
                + " AND " + COL_BOOKING_START + " < ?"
                + " AND " + COL_BOOKING_END + " > ?"
                + " AND " + COL_BOOKING_STATUS + " IN ('PENDING','APPROVED','CANCEL_REQUESTED'))"
                + " ORDER BY " + COL_ROOM_NAME;

        Cursor c = getReadableDatabase().rawQuery(
                sql, new String[]{date, endTime, startTime});

        try {
            while (c.moveToNext()) {
                rooms.add(readRoom(c));
            }
        } finally {
            c.close();
        }

        return rooms;
    }

    // Updates a room.
    public boolean updateRoom(RoomModel room) {

        ContentValues cv = new ContentValues();

        cv.put(COL_ROOM_NAME, room.getName());
        cv.put(COL_ROOM_TYPE, room.getType());
        cv.put(COL_ROOM_CAPACITY, room.getCapacity());
        cv.put(COL_ROOM_AVAILABLE, room.getAvailable() ? 1 : 0);

        int rows = getWritableDatabase().update(
                ROOMS_TABLE,
                cv,
                COL_ROOM_ID + " = ?",
                new String[]{String.valueOf(room.getId())}
        );

        return rows > 0;
    }

    // Deletes a room.
    public boolean deleteRoom(int roomId) {

        int rows = getWritableDatabase().delete(
                ROOMS_TABLE,
                COL_ROOM_ID + " = ?",
                new String[]{String.valueOf(roomId)}
        );

        return rows > 0;
    }

    // Converts a database row into a RoomModel.
    private RoomModel readRoom(Cursor c) {

        return new RoomModel(
                c.getInt(c.getColumnIndexOrThrow(COL_ROOM_ID)),
                c.getString(c.getColumnIndexOrThrow(COL_ROOM_NAME)),
                c.getString(c.getColumnIndexOrThrow(COL_ROOM_TYPE)),
                c.getInt(c.getColumnIndexOrThrow(COL_ROOM_CAPACITY)),
                c.getInt(c.getColumnIndexOrThrow(COL_ROOM_AVAILABLE)) == 1
        );
    }



    // CREATE a booking. Employees save PENDING requests. Managers save APPROVED bookings.
    // The overlap check and the insert happen in one transaction, so two bookings
    // cannot both pass the check.
    // Returns the new booking id, or BOOKING_CLASH, BOOKING_FAILED or BOOKING_INVALID.
    public long createBooking(BookingModel booking) {
        String status = booking.getStatus();

        // Only the two statuses a new booking can start with are allowed.
        if (!status.equals("PENDING") && !status.equals("APPROVED")) {
            return BOOKING_INVALID;
        }

        if (booking.getEndTime().compareTo(booking.getStartTime()) <= 0) {
            return BOOKING_INVALID;
        }

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (isRoomBooked(db, booking.getRoomId(), booking.getDate(),
                    booking.getStartTime(), booking.getEndTime())) {
                return BOOKING_CLASH;
            }

            ContentValues cv = new ContentValues();
            cv.put(COL_BOOKING_ROOM_ID, booking.getRoomId());
            cv.put(COL_BOOKING_USERNAME, booking.getUsername());
            cv.put(COL_BOOKING_DATE, booking.getDate());
            cv.put(COL_BOOKING_START, booking.getStartTime());
            cv.put(COL_BOOKING_END, booking.getEndTime());
            cv.put(COL_BOOKING_STATUS, status);

            long id = db.insert(BOOKINGS_TABLE, null, cv);
            if (id == -1) {
                return BOOKING_FAILED;
            }
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }
    // Checks whether an active booking overlaps the requested time.
    private boolean isRoomBooked(SQLiteDatabase db, int roomId,
                                 String date, String startTime,
                                 String endTime) {

        Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + BOOKINGS_TABLE
                        + " WHERE " + COL_BOOKING_ROOM_ID + " = ?"
                        + " AND " + COL_BOOKING_DATE + " = ?"
                        + " AND " + COL_BOOKING_START + " < ?"
                        + " AND " + COL_BOOKING_END + " > ?"
                        + " AND " + COL_BOOKING_STATUS + " IN ('PENDING','APPROVED','CANCEL_REQUESTED')",

                new String[]{
                        String.valueOf(roomId),
                        date,
                        endTime,
                        startTime
                });

        try {
            c.moveToFirst();
            return c.getInt(0) > 0;
        } finally {
            c.close();
        }
    }

    // Reads one employee's bookings, earliest first.
    public List<BookingModel> getBookingsForUser(String username) {

        List<BookingModel> bookings = new ArrayList<>();

        String sql = "SELECT b." + COL_BOOKING_ID
                + ", b." + COL_BOOKING_ROOM_ID
                + ", r." + COL_ROOM_NAME
                + ", b." + COL_BOOKING_USERNAME
                + ", b." + COL_BOOKING_DATE
                + ", b." + COL_BOOKING_START
                + ", b." + COL_BOOKING_END
                + ", b." + COL_BOOKING_STATUS
                + " FROM " + BOOKINGS_TABLE + " b"
                + " JOIN " + ROOMS_TABLE + " r ON r."
                + COL_ROOM_ID + " = b." + COL_BOOKING_ROOM_ID
                + " WHERE b." + COL_BOOKING_USERNAME + " = ?"
                + " ORDER BY b." + COL_BOOKING_DATE
                + ", b." + COL_BOOKING_START;

        Cursor c = getReadableDatabase().rawQuery(
                sql, new String[]{username});

        try {
            while (c.moveToNext()) {
                bookings.add(new BookingModel(
                        c.getInt(0),
                        c.getInt(1),
                        c.getString(2),
                        c.getString(3),
                        c.getString(4),
                        c.getString(5),
                        c.getString(6),
                        c.getString(7)
                ));
            }
        } finally {
            c.close();
        }

        return bookings;
    }

    // READ every booking, for the manager. Joins the room name for display.
    public List<BookingModel> getAllBookings() {
        List<BookingModel> bookings = new ArrayList<>();
        String sql = "SELECT b." + COL_BOOKING_ID + ", b." + COL_BOOKING_ROOM_ID
                + ", r." + COL_ROOM_NAME + ", b." + COL_BOOKING_USERNAME
                + ", b." + COL_BOOKING_DATE + ", b." + COL_BOOKING_START
                + ", b." + COL_BOOKING_END + ", b." + COL_BOOKING_STATUS
                + " FROM " + BOOKINGS_TABLE + " b"
                + " JOIN " + ROOMS_TABLE + " r ON r." + COL_ROOM_ID + " = b." + COL_BOOKING_ROOM_ID
                + " ORDER BY b." + COL_BOOKING_DATE + ", b." + COL_BOOKING_START;

        Cursor c = getReadableDatabase().rawQuery(sql, null);
        try {
            while (c.moveToNext()) {
                bookings.add(new BookingModel(
                        c.getInt(0), c.getInt(1), c.getString(2), c.getString(3),
                        c.getString(4), c.getString(5), c.getString(6), c.getString(7)));
            }
        } finally {
            c.close();
        }
        return bookings;
    }

    // Updates the status of a booking.
    public boolean updateBookingStatus(int bookingId, String status) {

        ContentValues cv = new ContentValues();
        cv.put(COL_BOOKING_STATUS, status);

        int rows = getWritableDatabase().update(
                BOOKINGS_TABLE,
                cv,
                COL_BOOKING_ID + " = ?",
                new String[]{String.valueOf(bookingId)}
        );

        return rows > 0;
    }

    // ---------- MANAGER DECISIONS ----------//
    // ---------- MANAGER DECISIONS ----------//
    // ---------- MANAGER DECISIONS ----------//

    // Return codes from approveBooking()
    public static final int DECIDE_OK = 1;
    public static final int DECIDE_CLASH = 2;      // an approved booking already covers this time
    public static final int DECIDE_NOT_FOUND = 3;  // booking missing, or no longer waiting for approval

    // READ the bookings that need a manager's decision: new requests and cancellation requests.
    public List<BookingModel> getBookingsNeedingDecision() {
        List<BookingModel> bookings = new ArrayList<>();
        String sql = "SELECT b." + COL_BOOKING_ID + ", b." + COL_BOOKING_ROOM_ID
                + ", r." + COL_ROOM_NAME + ", b." + COL_BOOKING_USERNAME
                + ", b." + COL_BOOKING_DATE + ", b." + COL_BOOKING_START
                + ", b." + COL_BOOKING_END + ", b." + COL_BOOKING_STATUS
                + " FROM " + BOOKINGS_TABLE + " b"
                + " JOIN " + ROOMS_TABLE + " r ON r." + COL_ROOM_ID + " = b." + COL_BOOKING_ROOM_ID
                + " WHERE b." + COL_BOOKING_STATUS + " IN ('PENDING','CANCEL_REQUESTED')"
                + " ORDER BY b." + COL_BOOKING_DATE + ", b." + COL_BOOKING_START;

        Cursor c = getReadableDatabase().rawQuery(sql, null);
        try {
            while (c.moveToNext()) {
                bookings.add(new BookingModel(
                        c.getInt(0), c.getInt(1), c.getString(2), c.getString(3),
                        c.getString(4), c.getString(5), c.getString(6), c.getString(7)));
            }
        } finally {
            c.close();
        }
        return bookings;
    }

    // Approves a PENDING request, but only if no APPROVED booking now overlaps it.
// The room may have been booked since the request was made, so the check runs again here.
    public int approveBooking(int bookingId) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            BookingModel booking = findBooking(db, bookingId);
            if (booking == null || !booking.getStatus().equals("PENDING")) {
                return DECIDE_NOT_FOUND;
            }
            if (overlapsApproved(db, booking)) {
                return DECIDE_CLASH;
            }
            setStatus(db, bookingId, "APPROVED");
            db.setTransactionSuccessful();
            return DECIDE_OK;
        } finally {
            db.endTransaction();
        }
    }

    // PENDING -> REJECTED
    public boolean rejectBooking(int bookingId) {
        return changeStatus(bookingId, "PENDING", "REJECTED");
    }

    // CANCEL_REQUESTED -> CANCELLED. This frees the room.
    public boolean approveCancellation(int bookingId) {
        return changeStatus(bookingId, "CANCEL_REQUESTED", "CANCELLED");
    }

    // CANCEL_REQUESTED -> APPROVED. The booking stays active and the room stays blocked.
    public boolean rejectCancellation(int bookingId) {
        return changeStatus(bookingId, "CANCEL_REQUESTED", "APPROVED");
    }

    // Changes the status only if the booking is still in the expected state.
// A stale screen can't overwrite a decision that was already made.
    private boolean changeStatus(int bookingId, String fromStatus, String toStatus) {
        ContentValues cv = new ContentValues();
        cv.put(COL_BOOKING_STATUS, toStatus);
        int rows = getWritableDatabase().update(BOOKINGS_TABLE, cv,
                COL_BOOKING_ID + " = ? AND " + COL_BOOKING_STATUS + " = ?",
                new String[]{String.valueOf(bookingId), fromStatus});
        return rows > 0;
    }

    private void setStatus(SQLiteDatabase db, int bookingId, String status) {
        ContentValues cv = new ContentValues();
        cv.put(COL_BOOKING_STATUS, status);
        db.update(BOOKINGS_TABLE, cv, COL_BOOKING_ID + " = ?",
                new String[]{String.valueOf(bookingId)});
    }

    private BookingModel findBooking(SQLiteDatabase db, int bookingId) {
        Cursor c = db.rawQuery(
                "SELECT " + COL_BOOKING_ID + ", " + COL_BOOKING_ROOM_ID + ", "
                        + COL_BOOKING_USERNAME + ", " + COL_BOOKING_DATE + ", "
                        + COL_BOOKING_START + ", " + COL_BOOKING_END + ", " + COL_BOOKING_STATUS
                        + " FROM " + BOOKINGS_TABLE + " WHERE " + COL_BOOKING_ID + " = ?",
                new String[]{String.valueOf(bookingId)});
        try {
            if (!c.moveToFirst()) return null;
            return new BookingModel(c.getInt(0), c.getInt(1), "",
                    c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getString(6));
        } finally {
            c.close();
        }
    }

    // True if an APPROVED booking for the same room and date overlaps this one.
    private boolean overlapsApproved(SQLiteDatabase db, BookingModel booking) {
        Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + BOOKINGS_TABLE
                        + " WHERE " + COL_BOOKING_ROOM_ID + " = ?"
                        + " AND " + COL_BOOKING_DATE + " = ?"
                        + " AND " + COL_BOOKING_START + " < ?"
                        + " AND " + COL_BOOKING_END + " > ?"
                        + " AND " + COL_BOOKING_STATUS + " = 'APPROVED'"
                        + " AND " + COL_BOOKING_ID + " != ?",
                new String[]{String.valueOf(booking.getRoomId()), booking.getDate(),
                        booking.getEndTime(), booking.getStartTime(),
                        String.valueOf(booking.getId())});
        try {
            c.moveToFirst();
            return c.getInt(0) > 0;
        } finally {
            c.close();
        }
    }
    // Asks for an active booking to be cancelled. It only changes a booking that belongs to
    // this user and is still PENDING or APPROVED. The room stays blocked until a manager decides.
    public boolean requestCancellation(int bookingId, String username, String reason) {
        ContentValues cv = new ContentValues();
        cv.put(COL_BOOKING_STATUS, "CANCEL_REQUESTED");
        cv.put(COL_BOOKING_CANCEL_REASON, reason);

        int rows = getWritableDatabase().update(BOOKINGS_TABLE, cv,
                COL_BOOKING_ID + " = ? AND " + COL_BOOKING_USERNAME + " = ? AND "
                        + COL_BOOKING_STATUS + " IN ('PENDING','APPROVED')",
                new String[]{String.valueOf(bookingId), username});
        return rows > 0;
    }
}
