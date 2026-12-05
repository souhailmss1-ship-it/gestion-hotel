package tn.gestionhotel.hotel.controller;

import tn.gestionhotel.hotel.dto.RoomRequest;
import tn.gestionhotel.hotel.dto.RoomResponse;
import tn.gestionhotel.hotel.service.RoomService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Contrôleur pour les endpoints des chambres.
 * Délègue la logique métier au RoomService.
 */
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    /** GET /api/v1/rooms */
    public List<RoomResponse> getAll() throws SQLException {
        return roomService.findAll();
    }

    /** GET /api/v1/rooms/{id} */
    public RoomResponse getById(int id) throws SQLException {
        return roomService.findById(id);
    }

    /** POST /api/v1/rooms */
    public RoomResponse create(RoomRequest request) throws SQLException {
        return roomService.create(request);
    }

    /** PUT /api/v1/rooms/{id} */
    public RoomResponse update(int id, RoomRequest request) throws SQLException {
        return roomService.update(id, request);
    }

    /** DELETE /api/v1/rooms/{id} — désactivation logique */
    public void disable(int id) throws SQLException {
        roomService.disable(id);
    }

    /** GET /api/v1/rooms/availability?checkIn=...&checkOut=... */
    public List<RoomResponse> getAvailable(LocalDate checkIn, LocalDate checkOut) throws SQLException {
        return roomService.findAvailable(checkIn, checkOut);
    }
}
