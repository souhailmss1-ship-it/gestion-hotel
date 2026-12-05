package tn.gestionhotel.hotel.service;

import tn.gestionhotel.hotel.dao.RoomDAO;
import tn.gestionhotel.hotel.dao.RoomTypeDAO;
import tn.gestionhotel.hotel.dto.RoomRequest;
import tn.gestionhotel.hotel.dto.RoomResponse;
import tn.gestionhotel.hotel.exception.BusinessException;
import tn.gestionhotel.hotel.exception.ConflictException;
import tn.gestionhotel.hotel.exception.ResourceNotFoundException;
import tn.gestionhotel.hotel.model.Room;
import tn.gestionhotel.hotel.model.RoomType;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service métier pour la gestion des chambres.
 */
public class RoomService {

    private final RoomDAO roomDAO;
    private final RoomTypeDAO roomTypeDAO;

    public RoomService(RoomDAO roomDAO, RoomTypeDAO roomTypeDAO) {
        this.roomDAO = roomDAO;
        this.roomTypeDAO = roomTypeDAO;
    }

    /**
     * Récupère toutes les chambres actives.
     */
    public List<RoomResponse> findAll() throws SQLException {
        return roomDAO.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Récupère une chambre par son ID.
     */
    public RoomResponse findById(int id) throws SQLException {
        Room room = roomDAO.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Chambre", id));
        return toResponse(room);
    }

    /**
     * Crée une nouvelle chambre.
     */
    public RoomResponse create(RoomRequest request) throws SQLException {
        validateRequest(request);

        if (roomDAO.existsByNumber(request.getNumber())) {
            throw new ConflictException("Une chambre avec le numéro '" + request.getNumber() + "' existe déjà.");
        }

        RoomType roomType = roomTypeDAO.findById(request.getRoomTypeId())
                .orElseThrow(() -> new BusinessException("Le type de chambre ID " + request.getRoomTypeId() + " n'existe pas."));

        Room room = new Room();
        room.setNumber(request.getNumber().trim());
        room.setFloor(request.getFloor());
        room.setRoomTypeId(request.getRoomTypeId());
        room.setHousekeepingStatus(Room.HousekeepingStatus.CLEAN);
        room.setEnabled(true);

        int id = roomDAO.create(room);
        return findById(id);
    }

    /**
     * Met à jour une chambre existante.
     */
    public RoomResponse update(int id, RoomRequest request) throws SQLException {
        Room existing = roomDAO.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Chambre", id));

        validateRequest(request);

        if (roomDAO.existsByNumberExcludingId(request.getNumber(), id)) {
            throw new ConflictException("Une autre chambre avec le numéro '" + request.getNumber() + "' existe déjà.");
        }

        if (request.getRoomTypeId() != null) {
            roomTypeDAO.findById(request.getRoomTypeId())
                    .orElseThrow(() -> new BusinessException("Le type de chambre ID " + request.getRoomTypeId() + " n'existe pas."));
        }

        existing.setNumber(request.getNumber().trim());
        existing.setFloor(request.getFloor());
        existing.setRoomTypeId(request.getRoomTypeId());

        if (request.getHousekeepingStatus() != null) {
            try {
                existing.setHousekeepingStatus(
                        Room.HousekeepingStatus.valueOf(request.getHousekeepingStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new BusinessException("Statut ménage invalide : " + request.getHousekeepingStatus()
                        + ". Valeurs acceptées : CLEAN, DIRTY, MAINTENANCE.");
            }
        }

        roomDAO.update(existing);
        return findById(id);
    }

    /**
     * Désactive logiquement une chambre (soft delete).
     */
    public void disable(int id) throws SQLException {
        roomDAO.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Chambre", id));
        roomDAO.disable(id);
    }

    /**
     * Récupère les chambres disponibles pour une période donnée.
     */
    public List<RoomResponse> findAvailable(LocalDate checkIn, LocalDate checkOut) throws SQLException {
        if (checkIn == null || checkOut == null) {
            throw new BusinessException("Les dates de check-in et check-out sont obligatoires.");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessException("La date de check-out doit être postérieure à la date de check-in.");
        }

        return roomDAO.findAvailable(checkIn, checkOut).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private void validateRequest(RoomRequest request) {
        if (request.getNumber() == null || request.getNumber().isBlank()) {
            throw new BusinessException("Le numéro de chambre est obligatoire.");
        }
        if (request.getFloor() == null) {
            throw new BusinessException("L'étage est obligatoire.");
        }
        if (request.getRoomTypeId() == null) {
            throw new BusinessException("Le type de chambre est obligatoire.");
        }
    }

    private RoomResponse toResponse(Room room) {
        RoomResponse response = new RoomResponse();
        response.setId(room.getId());
        response.setNumber(room.getNumber());
        response.setFloor(room.getFloor());
        response.setRoomTypeId(room.getRoomTypeId());
        response.setRoomTypeName(room.getRoomTypeName());
        response.setHousekeepingStatus(room.getHousekeepingStatus().name());
        response.setEnabled(room.isEnabled());
        response.setCreatedAt(room.getCreatedAt());
        response.setUpdatedAt(room.getUpdatedAt());

        // Charger le prix de base depuis le type
        try {
            RoomType rt = roomTypeDAO.findById(room.getRoomTypeId()).orElse(null);
            if (rt != null) {
                response.setBasePrice(rt.getBasePrice());
            }
        } catch (SQLException e) {
            // Prix non chargé, pas bloquant
        }

        return response;
    }
}
