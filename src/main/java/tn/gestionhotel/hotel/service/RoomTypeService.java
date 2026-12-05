package tn.gestionhotel.hotel.service;

import tn.gestionhotel.hotel.dao.RoomTypeDAO;
import tn.gestionhotel.hotel.dto.RoomTypeRequest;
import tn.gestionhotel.hotel.exception.BusinessException;
import tn.gestionhotel.hotel.exception.ConflictException;
import tn.gestionhotel.hotel.exception.ResourceNotFoundException;
import tn.gestionhotel.hotel.model.RoomType;

import java.sql.SQLException;
import java.util.List;

/**
 * Service métier pour la gestion des types de chambres.
 */
public class RoomTypeService {

    private final RoomTypeDAO roomTypeDAO;

    public RoomTypeService(RoomTypeDAO roomTypeDAO) {
        this.roomTypeDAO = roomTypeDAO;
    }

    /**
     * Récupère tous les types de chambres actifs.
     */
    public List<RoomType> findAll() throws SQLException {
        return roomTypeDAO.findAll();
    }

    /**
     * Récupère un type de chambre par son ID.
     */
    public RoomType findById(int id) throws SQLException {
        return roomTypeDAO.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Type de chambre", id));
    }

    /**
     * Crée un nouveau type de chambre.
     */
    public RoomType create(RoomTypeRequest request) throws SQLException {
        validateRequest(request);

        if (roomTypeDAO.existsByName(request.getName())) {
            throw new ConflictException("Un type de chambre avec le nom '" + request.getName() + "' existe déjà.");
        }

        RoomType roomType = new RoomType();
        roomType.setName(request.getName().trim());
        roomType.setDescription(request.getDescription());
        roomType.setCapacity(request.getCapacity());
        roomType.setBasePrice(request.getBasePrice());
        roomType.setEnabled(request.getEnabled() != null ? request.getEnabled() : true);

        int id = roomTypeDAO.create(roomType);
        return roomTypeDAO.findById(id)
                .orElseThrow(() -> new SQLException("Erreur après la création du type de chambre."));
    }

    /**
     * Met à jour un type de chambre existant.
     */
    public RoomType update(int id, RoomTypeRequest request) throws SQLException {
        RoomType existing = findById(id);
        validateRequest(request);

        if (roomTypeDAO.existsByNameExcludingId(request.getName(), id)) {
            throw new ConflictException("Un autre type de chambre avec le nom '" + request.getName() + "' existe déjà.");
        }

        existing.setName(request.getName().trim());
        existing.setDescription(request.getDescription());
        existing.setCapacity(request.getCapacity());
        existing.setBasePrice(request.getBasePrice());
        if (request.getEnabled() != null) {
            existing.setEnabled(request.getEnabled());
        }

        roomTypeDAO.update(existing);
        return roomTypeDAO.findById(id)
                .orElseThrow(() -> new SQLException("Erreur après la mise à jour du type de chambre."));
    }

    private void validateRequest(RoomTypeRequest request) {
        if (request.getName() == null || request.getName().isBlank()) {
            throw new BusinessException("Le nom du type de chambre est obligatoire.");
        }
        if (request.getCapacity() == null || request.getCapacity() <= 0) {
            throw new BusinessException("La capacité doit être supérieure à 0.");
        }
        if (request.getBasePrice() == null || request.getBasePrice().signum() < 0) {
            throw new BusinessException("Le prix de base ne peut pas être négatif.");
        }
    }
}
