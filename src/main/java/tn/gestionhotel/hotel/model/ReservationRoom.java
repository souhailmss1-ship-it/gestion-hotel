package tn.gestionhotel.hotel.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Représente l'association entre une réservation et une chambre,
 * avec le tarif par nuit appliqué au moment de la réservation.
 */
public class ReservationRoom {

    private int id;
    private int reservationId;
    private int roomId;
    private BigDecimal nightlyRate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Champ transient pour le numéro de chambre (jointure)
    private String roomNumber;

    public ReservationRoom() {
    }

    // --- Getters ---

    public int getId() {
        return id;
    }

    public int getReservationId() {
        return reservationId;
    }

    public int getRoomId() {
        return roomId;
    }

    public BigDecimal getNightlyRate() {
        return nightlyRate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    // --- Setters ---

    public void setId(int id) {
        this.id = id;
    }

    public void setReservationId(int reservationId) {
        this.reservationId = reservationId;
    }

    public void setRoomId(int roomId) {
        this.roomId = roomId;
    }

    public void setNightlyRate(BigDecimal nightlyRate) {
        this.nightlyRate = nightlyRate;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }
}
