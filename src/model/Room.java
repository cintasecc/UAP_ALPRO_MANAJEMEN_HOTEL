package model;

import model.Enums.*;

import java.util.ArrayList;
import java.util.List;

public class Room {
    private String id;
    private int number;
    private RoomType type;
    private long pricePerNight;
    private int capacity;
    private List<String> facilities;
    private int floor;
    private String description;
    private RoomStatus status;

    public Room(String id, int number, RoomType type, long pricePerNight, int capacity,
                List<String> facilities, int floor, String description, RoomStatus status) {
        this.id = id; this.number = number; this.type = type; this.pricePerNight = pricePerNight;
        this.capacity = capacity; this.facilities = new ArrayList<>(facilities); this.floor = floor;
        this.description = description; this.status = status;
    }

    public String getId() { return id; }
    public int getNumber() { return number; }
    public RoomType getType() { return type; }
    public long getPricePerNight() { return pricePerNight; }
    public int getCapacity() { return capacity; }
    public List<String> getFacilities() { return new ArrayList<>(facilities); }
    public int getFloor() { return floor; }
    public String getDescription() { return description; }
    public RoomStatus getStatus() { return status; }
    public void setNumber(int v) { number = v; }
    public void setType(RoomType v) { type = v; }
    public void setPricePerNight(long v) { pricePerNight = v; }
    public void setCapacity(int v) { capacity = v; }
    public void setFacilities(List<String> v) { facilities = new ArrayList<>(v); }
    public void setFloor(int v) { floor = v; }
    public void setDescription(String v) { description = v; }
    public void setStatus(RoomStatus v) { status = v; }

    public boolean hasFacility(String f) {
        for (String x : facilities) if (x.equalsIgnoreCase(f.trim())) return true;
        return false;
    }
    public String facilitiesText() { return String.join(", ", facilities); }

    @Override public String toString() { return number + " (" + type + ")"; }
}
