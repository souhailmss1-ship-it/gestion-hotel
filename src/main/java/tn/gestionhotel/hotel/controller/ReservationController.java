package tn.gestionhotel.hotel.controller;

import tn.gestionhotel.hotel.dto.ReservationRequest;
import tn.gestionhotel.hotel.dto.ReservationResponse;
import tn.gestionhotel.hotel.service.ReservationService;

import java.sql.SQLException;
import java.util.List;

/**
 * Contrôleur pour les endpoints des réservations.
 * Délègue la logique métier au ReservationService.
 */
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /** GET /api/v1/reservations ou GET /api/v1/reservations?status=... */
    public List<ReservationResponse> getAll(String statusFilter) throws SQLException {
        return reservationService.findAll(statusFilter);
    }

    /** GET /api/v1/reservations/{id} */
    public ReservationResponse getById(int id) throws SQLException {
        return reservationService.findById(id);
    }

    /** POST /api/v1/reservations */
    public ReservationResponse create(ReservationRequest request) throws SQLException {
        return reservationService.create(request);
    }

    /** PUT /api/v1/reservations/{id} */
    public ReservationResponse update(int id, ReservationRequest request) throws SQLException {
        return reservationService.update(id, request);
    }

    /** POST /api/v1/reservations/{id}/cancel */
    public ReservationResponse cancel(int id) throws SQLException {
        return reservationService.cancel(id);
    }

    /** POST /api/v1/reservations/{id}/check-in */
    public ReservationResponse checkIn(int id) throws SQLException {
        return reservationService.checkIn(id);
    }

    /** POST /api/v1/reservations/{id}/check-out */
    public ReservationResponse checkOut(int id) throws SQLException {
        return reservationService.checkOut(id);
    }
}
