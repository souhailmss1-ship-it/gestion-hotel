package tn.gestionhotel.hotel.dto;

import java.math.BigDecimal;

/**
 * DTO pour les requêtes de création/modification d'une chambre.
 */
public class RoomRequest {

    private String number;
    private Integer floor;
    private Integer roomTypeId;
    private String housekeepingStatus;

    public RoomRequest() {
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public Integer getFloor() {
        return floor;
    }

    public void setFloor(Integer floor) {
        this.floor = floor;
    }

    public Integer getRoomTypeId() {
        return roomTypeId;
    }

    public void setRoomTypeId(Integer roomTypeId) {
        this.roomTypeId = roomTypeId;
    }

    public String getHousekeepingStatus() {
        return housekeepingStatus;
    }

    public void setHousekeepingStatus(String housekeepingStatus) {
        this.housekeepingStatus = housekeepingStatus;
    }
}
