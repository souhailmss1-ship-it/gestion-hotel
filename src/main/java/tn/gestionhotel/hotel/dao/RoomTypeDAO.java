package tn.gestionhotel.hotel.dao;

import tn.gestionhotel.hotel.config.DatabaseConnection;
import tn.gestionhotel.hotel.model.RoomType;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO pour la gestion des types de chambres.
 */
public class RoomTypeDAO {

    /**
     * Récupère tous les types de chambres actifs.
     */
    public List<RoomType> findAll() throws SQLException {
        String sql = "SELECT * FROM room_types WHERE enabled = TRUE ORDER BY name";
        List<RoomType> types = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                types.add(mapRow(rs));
            }
        }
        return types;
    }

    /**
     * Récupère un type de chambre par son ID.
     */
    public Optional<RoomType> findById(int id) throws SQLException {
        String sql = "SELECT * FROM room_types WHERE id = ?";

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
     * Vérifie si un type de chambre existe avec le nom donné.
     */
    public boolean existsByName(String name) throws SQLException {
        String sql = "SELECT COUNT(*) FROM room_types WHERE name = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    /**
     * Vérifie si un autre type de chambre existe avec le même nom (pour la modification).
     */
    public boolean existsByNameExcludingId(String name, int id) throws SQLException {
        String sql = "SELECT COUNT(*) FROM room_types WHERE name = ? AND id != ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setInt(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    /**
     * Crée un nouveau type de chambre et retourne l'ID généré.
     */
    public int create(RoomType roomType) throws SQLException {
        String sql = "INSERT INTO room_types (name, description, capacity, base_price, enabled) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, roomType.getName());
            ps.setString(2, roomType.getDescription());
            ps.setInt(3, roomType.getCapacity());
            ps.setBigDecimal(4, roomType.getBasePrice());
            ps.setBoolean(5, roomType.isEnabled());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Échec de la création du type de chambre, aucun ID retourné.");
    }

    /**
     * Met à jour un type de chambre existant.
     */
    public void update(RoomType roomType) throws SQLException {
        String sql = "UPDATE room_types SET name = ?, description = ?, capacity = ?, base_price = ?, enabled = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, roomType.getName());
            ps.setString(2, roomType.getDescription());
            ps.setInt(3, roomType.getCapacity());
            ps.setBigDecimal(4, roomType.getBasePrice());
            ps.setBoolean(5, roomType.isEnabled());
            ps.setInt(6, roomType.getId());
            ps.executeUpdate();
        }
    }

    private RoomType mapRow(ResultSet rs) throws SQLException {
        RoomType rt = new RoomType();
        rt.setId(rs.getInt("id"));
        rt.setName(rs.getString("name"));
        rt.setDescription(rs.getString("description"));
        rt.setCapacity(rs.getInt("capacity"));
        rt.setBasePrice(rs.getBigDecimal("base_price"));
        rt.setEnabled(rs.getBoolean("enabled"));
        rt.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        rt.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        return rt;
    }
}
