package tn.gestionhotel.hotel.model;

import java.time.LocalDateTime;

/**
 * Représente une chambre de l'hôtel.
 */
public class Room {

    public enum HousekeepingStatus {
        CLEAN, DIRTY, MAINTENANCE
    }

    private int id;
    private String number;
    private int floor;
    private int roomTypeId;
    private HousekeepingStatus housekeepingStatus;
    private boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Champ transient pour le nom du type (jointure)
    private String roomTypeName;

    public Room() {
    }

    // --- Getters ---

    public int getId() {
        return id;
    }

    public String getNumber() {
        return number;
    }

    public int getFloor() {
        return floor;
    }

    public int getRoomTypeId() {
        return roomTypeId;
    }

    public HousekeepingStatus getHousekeepingStatus() {
        return housekeepingStatus;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getRoomTypeName() {
        return roomTypeName;
    }

    // --- Setters ---

    public void setId(int id) {
        this.id = id;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public void setFloor(int floor) {
        this.floor = floor;
    }

    public void setRoomTypeId(int roomTypeId) {
        this.roomTypeId = roomTypeId;
    }

    public void setHousekeepingStatus(HousekeepingStatus housekeepingStatus) {
        this.housekeepingStatus = housekeepingStatus;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public void setRoomTypeName(String roomTypeName) {
        this.roomTypeName = roomTypeName;
    }
}
