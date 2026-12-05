package tn.gestionhotel.hotel.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO pour les réponses contenant les informations d'une réservation.
 */
public class ReservationResponse {

    private int id;
    private String reference;
    private int customerId;
    private String customerFirstName;
    private String customerLastName;
    private Integer createdByUserId;
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private LocalDateTime actualCheckInAt;
    private LocalDateTime actualCheckOutAt;
    private String status;
    private int adults;
    private int children;
    private BigDecimal totalAmount;
    private String notes;
    private List<RoomDetail> rooms;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ReservationResponse() {
    }

    /**
     * Détail d'une chambre associée à la réservation.
     */
    public static class RoomDetail {
        private int roomId;
        private String roomNumber;
        private BigDecimal nightlyRate;

        public RoomDetail() {
        }

        public int getRoomId() {
            return roomId;
        }

        public void setRoomId(int roomId) {
            this.roomId = roomId;
        }

        public String getRoomNumber() {
            return roomNumber;
        }

        public void setRoomNumber(String roomNumber) {
            this.roomNumber = roomNumber;
        }

        public BigDecimal getNightlyRate() {
            return nightlyRate;
        }

        public void setNightlyRate(BigDecimal nightlyRate) {
            this.nightlyRate = nightlyRate;
        }
    }

    // --- Getters ---

    public int getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public int getCustomerId() {
        return customerId;
    }

    public String getCustomerFirstName() {
        return customerFirstName;
    }

    public String getCustomerLastName() {
        return customerLastName;
    }

    public Integer getCreatedByUserId() {
        return createdByUserId;
    }

    public LocalDate getCheckInDate() {
        return checkInDate;
    }

    public LocalDate getCheckOutDate() {
        return checkOutDate;
    }

    public LocalDateTime getActualCheckInAt() {
        return actualCheckInAt;
    }

    public LocalDateTime getActualCheckOutAt() {
        return actualCheckOutAt;
    }

    public String getStatus() {
        return status;
    }

    public int getAdults() {
        return adults;
    }

    public int getChildren() {
        return children;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getNotes() {
        return notes;
    }

    public List<RoomDetail> getRooms() {
        return rooms;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    // --- Setters ---

    public void setId(int id) {
        this.id = id;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public void setCustomerId(int customerId) {
        this.customerId = customerId;
    }

    public void setCustomerFirstName(String customerFirstName) {
        this.customerFirstName = customerFirstName;
    }

    public void setCustomerLastName(String customerLastName) {
        this.customerLastName = customerLastName;
    }

    public void setCreatedByUserId(Integer createdByUserId) {
        this.createdByUserId = createdByUserId;
    }

    public void setCheckInDate(LocalDate checkInDate) {
        this.checkInDate = checkInDate;
    }

    public void setCheckOutDate(LocalDate checkOutDate) {
        this.checkOutDate = checkOutDate;
    }

    public void setActualCheckInAt(LocalDateTime actualCheckInAt) {
        this.actualCheckInAt = actualCheckInAt;
    }

    public void setActualCheckOutAt(LocalDateTime actualCheckOutAt) {
        this.actualCheckOutAt = actualCheckOutAt;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setAdults(int adults) {
        this.adults = adults;
    }

    public void setChildren(int children) {
        this.children = children;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setRooms(List<RoomDetail> rooms) {
        this.rooms = rooms;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
