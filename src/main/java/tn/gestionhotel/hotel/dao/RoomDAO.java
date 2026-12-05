package tn.gestionhotel.hotel.dao;

import tn.gestionhotel.hotel.config.DatabaseConnection;
import tn.gestionhotel.hotel.model.Room;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO pour la gestion des chambres.
 */
public class RoomDAO {

    /**
     * Récupère toutes les chambres actives avec le nom du type.
     */
    public List<Room> findAll() throws SQLException {
        String sql = """
            SELECT r.*, rt.name AS room_type_name
            FROM rooms r
            JOIN room_types rt ON r.room_type_id = rt.id
            WHERE r.enabled = TRUE
            ORDER BY r.number
            """;
        List<Room> rooms = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                rooms.add(mapRow(rs));
            }
        }
        return rooms;
    }

    /**
     * Récupère une chambre par son ID.
     */
    public Optional<Room> findById(int id) throws SQLException {
        String sql = """
            SELECT r.*, rt.name AS room_type_name
            FROM rooms r
            JOIN room_types rt ON r.room_type_id = rt.id
            WHERE r.id = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Vérifie si un numéro de chambre existe déjà.
     */
    public boolean existsByNumber(String number) throws SQLException {
        String sql = "SELECT COUNT(*) FROM rooms WHERE number = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, number);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    /**
     * Vérifie si un autre chambre existe avec le même numéro (pour la modification).
     */
    public boolean existsByNumberExcludingId(String number, int id) throws SQLException {
        String sql = "SELECT COUNT(*) FROM rooms WHERE number = ? AND id != ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, number);
            ps.setInt(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    /**
     * Crée une nouvelle chambre et retourne l'ID généré.
     */
    public int create(Room room) throws SQLException {
        String sql = "INSERT INTO rooms (number, floor, room_type_id, housekeeping_status, enabled) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, room.getNumber());
            ps.setInt(2, room.getFloor());
            ps.setInt(3, room.getRoomTypeId());
            ps.setString(4, room.getHousekeepingStatus().name());
            ps.setBoolean(5, room.isEnabled());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Échec de la création de la chambre, aucun ID retourné.");
    }

    /**
     * Met à jour une chambre existante.
     */
    public void update(Room room) throws SQLException {
        String sql = "UPDATE rooms SET number = ?, floor = ?, room_type_id = ?, housekeeping_status = ?, enabled = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, room.getNumber());
            ps.setInt(2, room.getFloor());
            ps.setInt(3, room.getRoomTypeId());
            ps.setString(4, room.getHousekeepingStatus().name());
            ps.setBoolean(5, room.isEnabled());
            ps.setInt(6, room.getId());
            ps.executeUpdate();
        }
    }

    /**
     * Désactive logiquement une chambre (soft delete).
     */
    public void disable(int id) throws SQLException {
        String sql = "UPDATE rooms SET enabled = FALSE WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /**
     * Récupère les chambres disponibles pour une période donnée.
     * Une chambre est disponible si :
     * - Elle est active (enabled)
     * - Elle n'est pas en MAINTENANCE
     * - Elle n'est pas réservée (réservation non annulée) sur la période
     *
     * Le check-out est exclusif : une chambre libérée le 22 peut être réservée à partir du 22.
     */
    public List<Room> findAvailable(LocalDate checkIn, LocalDate checkOut) throws SQLException {
        String sql = """
            SELECT r.*, rt.name AS room_type_name
            FROM rooms r
            JOIN room_types rt ON r.room_type_id = rt.id
            WHERE r.enabled = TRUE
              AND r.housekeeping_status != 'MAINTENANCE'
              AND r.id NOT IN (
                  SELECT rr.room_id
                  FROM reservation_rooms rr
                  JOIN reservations res ON rr.reservation_id = res.id
                  WHERE res.status NOT IN ('CANCELLED', 'CHECKED_OUT')
                    AND res.check_in_date < ?
                    AND res.check_out_date > ?
              )
            ORDER BY r.number
            """;
        List<Room> rooms = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(checkOut));
            ps.setDate(2, Date.valueOf(checkIn));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rooms.add(mapRow(rs));
                }
            }
        }
        return rooms;
    }

    /**
     * Récupère le nombre total de chambres actives.
     */
    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM rooms WHERE enabled = TRUE";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            rs.next();
            return rs.getInt(1);
        }
    }

    /**
     * Récupère le nombre de chambres actuellement occupées
     * (ayant une réservation CHECKED_IN).
     */
    public int countOccupied() throws SQLException {
        String sql = """
            SELECT COUNT(DISTINCT rr.room_id)
            FROM reservation_rooms rr
            JOIN reservations res ON rr.reservation_id = res.id
            WHERE res.status = 'CHECKED_IN'
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            rs.next();
            return rs.getInt(1);
        }
    }

    /**
     * Met à jour le statut ménage d'une chambre (utilisé dans une transaction existante).
     */
    public void updateHousekeepingStatus(Connection conn, int roomId, Room.HousekeepingStatus status) throws SQLException {
        String sql = "UPDATE rooms SET housekeeping_status = ? WHERE id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, roomId);
            ps.executeUpdate();
        }
    }

    private Room mapRow(ResultSet rs) throws SQLException {
        Room room = new Room();
        room.setId(rs.getInt("id"));
        room.setNumber(rs.getString("number"));
        room.setFloor(rs.getInt("floor"));
        room.setRoomTypeId(rs.getInt("room_type_id"));
        room.setHousekeepingStatus(Room.HousekeepingStatus.valueOf(rs.getString("housekeeping_status")));
        room.setEnabled(rs.getBoolean("enabled"));
        room.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        room.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        room.setRoomTypeName(rs.getString("room_type_name"));
        return room;
    }
}
