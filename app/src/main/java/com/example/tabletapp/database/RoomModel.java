package com.example.tabletapp.database;

public class RoomModel {

    private final int id;          // -1 means not saved yet
    private final String name;     // e.g. "Meeting Room 1"
    private final String type;     // "MEETING" or "SEMINAR"
    private final int capacity;
    private boolean available; // true if the room can be booked

    public RoomModel(int id, String name, String type, int capacity, boolean available) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.capacity = capacity;
        this.available = available;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getType() { return type; }
    public int getCapacity() {return capacity; }
    public boolean getAvailable() { return available; }

    @Override
    public String toString() {
        return name + " (" + type + ", capacity " + capacity + "available" + available +")";
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

}