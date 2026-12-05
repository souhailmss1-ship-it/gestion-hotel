package tn.gestionhotel.hotel.dao;

import tn.gestionhotel.hotel.config.DatabaseConnection;
import tn.gestionhotel.hotel.model.Reservation;
import tn.gestionhotel.hotel.model.ReservationRoom;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * DAO pour la gestion des réservations.
 * Gère les transactions atomiques pour les réservations multi-chambres.
 */
public class ReservationDAO {

    /**
     * Récupère toutes les réservations avec les informations client.
     */
    public List<Reservation> findAll() throws SQLException {
        String sql = """
            SELECT r.*, c.first_name AS customer_first_name, c.last_name AS customer_last_name
            FROM reservations r
            JOIN customers c ON r.customer_id = c.id
            ORDER BY r.created_at DESC
            """;
        List<Reservation> reservations = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                reservations.add(mapRow(rs));
            }
        }

        // Charger les chambres pour chaque réservation
        for (Reservation reservation : reservations) {
            reservation.setRooms(findRoomsByReservationId(reservation.getId()));
        }
        return reservations;
    }

    /**
     * Récupère les réservations filtrées par statut.
     */
    public List<Reservation> findByStatus(Reservation.Status status) throws SQLException {
        String sql = """
            SELECT r.*, c.first_name AS customer_first_name, c.last_name AS customer_last_name
            FROM reservations r
            JOIN customers c ON r.customer_id = c.id
            WHERE r.status = ?
            ORDER BY r.check_in_date
            """;
        List<Reservation> reservations = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    reservations.add(mapRow(rs));
                }
            }
        }

        for (Reservation reservation : reservations) {
            reservation.setRooms(findRoomsByReservationId(reservation.getId()));
        }
        return reservations;
    }

    /**
     * Récupère une réservation par son ID avec les détails des chambres.
     */
    public Optional<Reservation> findById(int id) throws SQLException {
        String sql = """
            SELECT r.*, c.first_name AS customer_first_name, c.last_name AS customer_last_name
            FROM reservations r
            JOIN customers c ON r.customer_id = c.id
            WHERE r.id = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Reservation reservation = mapRow(rs);
                    reservation.setRooms(findRoomsByReservationId(id));
                    return Optional.of(reservation);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Récupère les réservations d'un client.
     */
    public List<Reservation> findByCustomerId(int customerId) throws SQLException {
        String sql = """
            SELECT r.*, c.first_name AS customer_first_name, c.last_name AS customer_last_name
            FROM reservations r
            JOIN customers c ON r.customer_id = c.id
            WHERE r.customer_id = ?
            ORDER BY r.check_in_date DESC
            """;
        List<Reservation> reservations = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, String.valueOf(customerId));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    reservations.add(mapRow(rs));
                }
            }
        }

        for (Reservation reservation : reservations) {
            reservation.setRooms(findRoomsByReservationId(reservation.getId()));
        }
        return reservations;
    }

    /**
     * Crée une réservation avec ses chambres de manière atomique.
     * Utilise SELECT ... FOR UPDATE pour verrouiller les chambres et prévenir les doubles réservations.
     *
     * @param reservation La réservation à créer
     * @param roomIds     Les IDs des chambres à réserver (triés pour éviter les deadlocks)
     * @param nightlyRates Les tarifs par nuit pour chaque chambre (même ordre que roomIds)
     * @return L'ID de la réservation créée
     */
    public int createWithRooms(Reservation reservation, List<Integer> roomIds, List<BigDecimal> nightlyRates) throws SQLException {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Verrouiller les chambres dans un ordre stable (par ID croissant)
            List<Integer> sortedRoomIds = new ArrayList<>(roomIds);
            Collections.sort(sortedRoomIds);

            StringBuilder lockSql = new StringBuilder(
                    "SELECT id FROM rooms WHERE id IN (");
            for (int i = 0; i < sortedRoomIds.size(); i++) {
                lockSql.append(i > 0 ? ",?" : "?");
            }
            lockSql.append(") FOR UPDATE");

            try (PreparedStatement lockPs = conn.prepareStatement(lockSql.toString())) {
                for (int i = 0; i < sortedRoomIds.size(); i++) {
                    lockPs.setInt(i + 1, sortedRoomIds.get(i));
                }
                lockPs.executeQuery();
            }

            // 2. Vérifier la disponibilité de chaque chambre dans la transaction
            String checkSql = """
                SELECT COUNT(*) FROM reservation_rooms rr
                JOIN reservations res ON rr.reservation_id = res.id
                WHERE rr.room_id = ?
                  AND res.status NOT IN ('CANCELLED', 'CHECKED_OUT')
                  AND res.check_in_date < ?
                  AND res.check_out_date > ?
                """;

            try (PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
                for (int roomId : roomIds) {
                    checkPs.setInt(1, roomId);
                    checkPs.setDate(2, Date.valueOf(reservation.getCheckOutDate()));
                    checkPs.setDate(3, Date.valueOf(reservation.getCheckInDate()));
                    try (ResultSet rs = checkPs.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) > 0) {
                            throw new SQLException("CONFLICT:La chambre ID " + roomId
                                    + " n'est pas disponible pour la période demandée.");
                        }
                    }
                }
            }

            // 3. Vérifier que les chambres ne sont pas en maintenance
            String maintenanceSql = "SELECT id, number FROM rooms WHERE id = ? AND housekeeping_status = 'MAINTENANCE'";
            try (PreparedStatement mps = conn.prepareStatement(maintenanceSql)) {
                for (int roomId : roomIds) {
                    mps.setInt(1, roomId);
                    try (ResultSet rs = mps.executeQuery()) {
                        if (rs.next()) {
                            throw new SQLException("CONFLICT:La chambre " + rs.getString("number")
                                    + " est en maintenance et ne peut pas être réservée.");
                        }
                    }
                }
            }

            // 4. Insérer la réservation
            String insertResSql = """
                INSERT INTO reservations (reference, customer_id, created_by_user_id,
                    check_in_date, check_out_date, status, adults, children, total_amount, notes)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

            int reservationId;
            try (PreparedStatement resPs = conn.prepareStatement(insertResSql, Statement.RETURN_GENERATED_KEYS)) {
                resPs.setString(1, reservation.getReference());
                resPs.setInt(2, reservation.getCustomerId());
                if (reservation.getCreatedByUserId() != null) {
                    resPs.setInt(3, reservation.getCreatedByUserId());
                } else {
                    resPs.setNull(3, Types.INTEGER);
                }
                resPs.setDate(4, Date.valueOf(reservation.getCheckInDate()));
                resPs.setDate(5, Date.valueOf(reservation.getCheckOutDate()));
                resPs.setString(6, reservation.getStatus().name());
                resPs.setInt(7, reservation.getAdults());
                resPs.setInt(8, reservation.getChildren());
                resPs.setBigDecimal(9, reservation.getTotalAmount());
                resPs.setString(10, reservation.getNotes());
                resPs.executeUpdate();

                try (ResultSet keys = resPs.getGeneratedKeys()) {
                    if (keys.next()) {
                        reservationId = keys.getInt(1);
                    } else {
                        throw new SQLException("Échec de la création de la réservation.");
                    }
                }
            }

            // 5. Insérer les associations chambre-réservation
            String insertRoomSql = "INSERT INTO reservation_rooms (reservation_id, room_id, nightly_rate) VALUES (?, ?, ?)";
            try (PreparedStatement roomPs = conn.prepareStatement(insertRoomSql)) {
                for (int i = 0; i < roomIds.size(); i++) {
                    roomPs.setInt(1, reservationId);
                    roomPs.setInt(2, roomIds.get(i));
                    roomPs.setBigDecimal(3, nightlyRates.get(i));
                    roomPs.addBatch();
                }
                roomPs.executeBatch();
            }

            conn.commit();
            return reservationId;

        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException closeEx) {
                    // Ignorer l'erreur de fermeture
                }
            }
        }
    }

    /**
     * Met à jour les informations de base d'une réservation (hors chambres).
     */
    public void update(Reservation reservation) throws SQLException {
        String sql = """
            UPDATE reservations SET
                check_in_date = ?, check_out_date = ?, status = ?,
                adults = ?, children = ?, total_amount = ?, notes = ?,
                actual_check_in_at = ?, actual_check_out_at = ?
            WHERE id = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(reservation.getCheckInDate()));
            ps.setDate(2, Date.valueOf(reservation.getCheckOutDate()));
            ps.setString(3, reservation.getStatus().name());
            ps.setInt(4, reservation.getAdults());
            ps.setInt(5, reservation.getChildren());
            ps.setBigDecimal(6, reservation.getTotalAmount());
            ps.setString(7, reservation.getNotes());

            if (reservation.getActualCheckInAt() != null) {
                ps.setTimestamp(8, Timestamp.valueOf(reservation.getActualCheckInAt()));
            } else {
                ps.setNull(8, Types.TIMESTAMP);
            }
            if (reservation.getActualCheckOutAt() != null) {
                ps.setTimestamp(9, Timestamp.valueOf(reservation.getActualCheckOutAt()));
            } else {
                ps.setNull(9, Types.TIMESTAMP);
            }

            ps.setInt(10, reservation.getId());
            ps.executeUpdate();
        }
    }

    /**
     * Met à jour le statut d'une réservation et effectue les opérations
     * associées (check-in/check-out) dans une transaction.
     */
    public void updateStatusWithTransaction(Reservation reservation) throws SQLException {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            String sql = """
                UPDATE reservations SET status = ?,
                    actual_check_in_at = ?, actual_check_out_at = ?
                WHERE id = ?
                """;

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, reservation.getStatus().name());

                if (reservation.getActualCheckInAt() != null) {
                    ps.setTimestamp(2, Timestamp.valueOf(reservation.getActualCheckInAt()));
                } else {
                    ps.setNull(2, Types.TIMESTAMP);
                }
                if (reservation.getActualCheckOutAt() != null) {
                    ps.setTimestamp(3, Timestamp.valueOf(reservation.getActualCheckOutAt()));
                } else {
                    ps.setNull(3, Types.TIMESTAMP);
                }

                ps.setInt(4, reservation.getId());
                ps.executeUpdate();
            }

            // Si check-out, marquer les chambres comme DIRTY
            if (reservation.getStatus() == Reservation.Status.CHECKED_OUT) {
                String updateRoomSql = """
                    UPDATE rooms SET housekeeping_status = 'DIRTY'
                    WHERE id IN (
                        SELECT room_id FROM reservation_rooms WHERE reservation_id = ?
                    )
                    """;
                try (PreparedStatement ps = conn.prepareStatement(updateRoomSql)) {
                    ps.setInt(1, reservation.getId());
                    ps.executeUpdate();
                }
            }

            conn.commit();

        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException closeEx) {
                    // Ignorer
                }
            }
        }
    }

    /**
     * Récupère les chambres associées à une réservation.
     */
    public List<ReservationRoom> findRoomsByReservationId(int reservationId) throws SQLException {
        String sql = """
            SELECT rr.*, r.number AS room_number
            FROM reservation_rooms rr
            JOIN rooms r ON rr.room_id = r.id
            WHERE rr.reservation_id = ?
            ORDER BY r.number
            """;
        List<ReservationRoom> rooms = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReservationRoom rr = new ReservationRoom();
                    rr.setId(rs.getInt("id"));
                    rr.setReservationId(rs.getInt("reservation_id"));
                    rr.setRoomId(rs.getInt("room_id"));
                    rr.setNightlyRate(rs.getBigDecimal("nightly_rate"));
                    rr.setRoomNumber(rs.getString("room_number"));
                    rr.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    rr.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                    rooms.add(rr);
                }
            }
        }
        return rooms;
    }

    // --- Méthodes pour le Dashboard ---

    /**
     * Nombre de réservations dont la date d'arrivée est aujourd'hui.
     */
    public int countTodayArrivals() throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservations WHERE check_in_date = ? AND status IN ('CONFIRMED', 'PENDING')";
        return countByDate(sql);
    }

    /**
     * Nombre de réservations dont la date de départ est aujourd'hui.
     */
    public int countTodayDepartures() throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservations WHERE check_out_date = ? AND status = 'CHECKED_IN'";
        return countByDate(sql);
    }

    /**
     * Nombre de réservations actives pour aujourd'hui.
     */
    public int countTodayReservations() throws SQLException {
        String sql = """
            SELECT COUNT(*) FROM reservations
            WHERE check_in_date <= ? AND check_out_date > ?
              AND status NOT IN ('CANCELLED', 'CHECKED_OUT')
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            Date today = Date.valueOf(LocalDate.now());
            ps.setDate(1, today);
            ps.setDate(2, today);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private int countByDate(String sql) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(LocalDate.now()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private Reservation mapRow(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setId(rs.getInt("id"));
        r.setReference(rs.getString("reference"));
        r.setCustomerId(rs.getInt("customer_id"));

        int createdByUserId = rs.getInt("created_by_user_id");
        r.setCreatedByUserId(rs.wasNull() ? null : createdByUserId);

        r.setCheckInDate(rs.getDate("check_in_date").toLocalDate());
        r.setCheckOutDate(rs.getDate("check_out_date").toLocalDate());

        Timestamp actualCheckIn = rs.getTimestamp("actual_check_in_at");
        r.setActualCheckInAt(actualCheckIn != null ? actualCheckIn.toLocalDateTime() : null);

        Timestamp actualCheckOut = rs.getTimestamp("actual_check_out_at");
        r.setActualCheckOutAt(actualCheckOut != null ? actualCheckOut.toLocalDateTime() : null);

        r.setStatus(Reservation.Status.valueOf(rs.getString("status")));
        r.setAdults(rs.getInt("adults"));
        r.setChildren(rs.getInt("children"));
        r.setTotalAmount(rs.getBigDecimal("total_amount"));
        r.setNotes(rs.getString("notes"));
        r.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        r.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());

        // Champs de jointure
        try {
            r.setCustomerFirstName(rs.getString("customer_first_name"));
            r.setCustomerLastName(rs.getString("customer_last_name"));
        } catch (SQLException ignored) {
            // Colonnes non présentes dans toutes les requêtes
        }

        return r;
    }
}
