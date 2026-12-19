package com.example.tabletapp.database;

public class RoomModel {

    private int id;            // database id, -1 means "not saved yet"
    private String name;       // e.g. "Meeting Room 1"
    private String email;      // contact email for the room
    private boolean manager;   // true if a manager-only room
    private int room;          // room capacity or number
    private boolean available; // true if the room can be booked

    public RoomModel(int id, String name, String email, boolean manager, int room, boolean available) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.manager = manager;
        this.room = room;
        this.available = available;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public boolean getManager() { return manager; }
    public int getRoom() { return room; }
    public boolean getAvailable() { return available; }

    @Override
    public String toString() {
        return "RoomModel{id=" + id + ", name=" + name + ", available=" + available + "}";
    }
}