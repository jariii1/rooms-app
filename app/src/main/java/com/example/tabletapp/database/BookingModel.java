package com.example.tabletapp.database;

public class BookingModel {

    private final int id;            // -1 means not saved yet
    private final int roomId;
    private final String roomName;   // filled in by a JOIN when reading, empty when creating
    private final String username;   // the signed-in employee
    private final String date;       // yyyy-MM-dd, e.g. 2027-01-11
    private final String startTime;  // HH:mm, e.g. 15:00
    private final String endTime;    // HH:mm, e.g. 16:00
    private final String status;     // PENDING, APPROVED, REJECTED or CANCELLED

    public BookingModel(int id, int roomId, String roomName, String username,
                        String date, String startTime, String endTime, String status) {
        this.id = id;
        this.roomId = roomId;
        this.roomName = roomName;
        this.username = username;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
    }

    public int getId() { return id; }
    public int getRoomId() { return roomId; }
    public String getRoomName() { return roomName; }
    public String getUsername() { return username; }
    public String getDate() { return date; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public String getStatus() { return status; }
}