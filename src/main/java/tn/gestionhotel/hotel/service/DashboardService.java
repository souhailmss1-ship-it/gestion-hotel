package tn.gestionhotel.hotel.service;

import tn.gestionhotel.hotel.dao.ReservationDAO;
import tn.gestionhotel.hotel.dao.RoomDAO;
import tn.gestionhotel.hotel.dto.DashboardResponse;

import java.sql.SQLException;

/**
 * Service pour les statistiques du dashboard.
 */
public class DashboardService {

    private final RoomDAO roomDAO;
    private final ReservationDAO reservationDAO;

    public DashboardService(RoomDAO roomDAO, ReservationDAO reservationDAO) {
        this.roomDAO = roomDAO;
        this.reservationDAO = reservationDAO;
    }

    /**
     * Calcule les statistiques globales du dashboard.
     */
    public DashboardResponse getSummary() throws SQLException {
        DashboardResponse response = new DashboardResponse();

        int totalRooms = roomDAO.countAll();
        int occupiedRooms = roomDAO.countOccupied();

        response.setTotalRooms(totalRooms);
        response.setOccupiedRooms(occupiedRooms);
        response.setAvailableRooms(totalRooms - occupiedRooms);
        response.setTodayReservations(reservationDAO.countTodayReservations());
        response.setTodayArrivals(reservationDAO.countTodayArrivals());
        response.setTodayDepartures(reservationDAO.countTodayDepartures());

        return response;
    }
}
