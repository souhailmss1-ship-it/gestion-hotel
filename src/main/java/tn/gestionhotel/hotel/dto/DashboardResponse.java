package tn.gestionhotel.hotel.dto;

/**
 * DTO pour les réponses du dashboard.
 */
public class DashboardResponse {

    private int totalRooms;
    private int occupiedRooms;
    private int availableRooms;
    private int todayReservations;
    private int todayArrivals;
    private int todayDepartures;

    public DashboardResponse() {
    }

    public int getTotalRooms() {
        return totalRooms;
    }

    public void setTotalRooms(int totalRooms) {
        this.totalRooms = totalRooms;
    }

    public int getOccupiedRooms() {
        return occupiedRooms;
    }

    public void setOccupiedRooms(int occupiedRooms) {
        this.occupiedRooms = occupiedRooms;
    }

    public int getAvailableRooms() {
        return availableRooms;
    }

    public void setAvailableRooms(int availableRooms) {
        this.availableRooms = availableRooms;
    }

    public int getTodayReservations() {
        return todayReservations;
    }

    public void setTodayReservations(int todayReservations) {
        this.todayReservations = todayReservations;
    }

    public int getTodayArrivals() {
        return todayArrivals;
    }

    public void setTodayArrivals(int todayArrivals) {
        this.todayArrivals = todayArrivals;
    }

    public int getTodayDepartures() {
        return todayDepartures;
    }

    public void setTodayDepartures(int todayDepartures) {
        this.todayDepartures = todayDepartures;
    }
}
