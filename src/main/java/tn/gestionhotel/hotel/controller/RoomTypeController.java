package tn.gestionhotel.hotel.controller;

import tn.gestionhotel.hotel.dto.RoomTypeRequest;
import tn.gestionhotel.hotel.model.RoomType;
import tn.gestionhotel.hotel.service.RoomTypeService;

import java.sql.SQLException;
import java.util.List;

/**
 * Contrôleur pour les endpoints des types de chambres.
 * Délègue la logique métier au RoomTypeService.
 */
public class RoomTypeController {

    private final RoomTypeService roomTypeService;

    public RoomTypeController(RoomTypeService roomTypeService) {
        this.roomTypeService = roomTypeService;
    }

    /** GET /api/v1/room-types */
    public List<RoomType> getAll() throws SQLException {
        return roomTypeService.findAll();
    }

    /** POST /api/v1/room-types */
    public RoomType create(RoomTypeRequest request) throws SQLException {
        return roomTypeService.create(request);
    }

    /** PUT /api/v1/room-types/{id} */
    public RoomType update(int id, RoomTypeRequest request) throws SQLException {
        return roomTypeService.update(id, request);
    }
}
