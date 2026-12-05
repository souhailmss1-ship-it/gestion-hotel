package tn.gestionhotel.hotel.service;

import tn.gestionhotel.hotel.dao.CustomerDAO;
import tn.gestionhotel.hotel.dao.ReservationDAO;
import tn.gestionhotel.hotel.dao.RoomDAO;
import tn.gestionhotel.hotel.dao.RoomTypeDAO;
import tn.gestionhotel.hotel.dto.ReservationRequest;
import tn.gestionhotel.hotel.dto.ReservationResponse;
import tn.gestionhotel.hotel.exception.BusinessException;
import tn.gestionhotel.hotel.exception.ConflictException;
import tn.gestionhotel.hotel.exception.ResourceNotFoundException;
import tn.gestionhotel.hotel.model.Reservation;
import tn.gestionhotel.hotel.model.ReservationRoom;
import tn.gestionhotel.hotel.model.Room;
import tn.gestionhotel.hotel.model.RoomType;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service métier pour la gestion des réservations.
 * Contient la logique de vérification des disponibilités, calcul des montants
 * et transitions de statut.
 */
public class ReservationService {

    private final ReservationDAO reservationDAO;
    private final RoomDAO roomDAO;
    private final RoomTypeDAO roomTypeDAO;
    private final CustomerDAO customerDAO;

    public ReservationService(ReservationDAO reservationDAO, RoomDAO roomDAO,
                              RoomTypeDAO roomTypeDAO, CustomerDAO customerDAO) {
        this.reservationDAO = reservationDAO;
        this.roomDAO = roomDAO;
        this.roomTypeDAO = roomTypeDAO;
        this.customerDAO = customerDAO;
    }

    /**
     * Récupère toutes les réservations, avec filtre optionnel par statut.
     */
    public List<ReservationResponse> findAll(String statusFilter) throws SQLException {
        List<Reservation> reservations;

        if (statusFilter != null && !statusFilter.isBlank()) {
            try {
                Reservation.Status status = Reservation.Status.valueOf(statusFilter.toUpperCase());
                reservations = reservationDAO.findByStatus(status);
            } catch (IllegalArgumentException e) {
                throw new BusinessException("Statut invalide : " + statusFilter
                        + ". Valeurs acceptées : PENDING, CONFIRMED, CHECKED_IN, CHECKED_OUT, CANCELLED.");
            }
        } else {
            reservations = reservationDAO.findAll();
        }

        return reservations.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Récupère une réservation par son ID.
     */
    public ReservationResponse findById(int id) throws SQLException {
        Reservation reservation = reservationDAO.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation", id));
        return toResponse(reservation);
    }

    /**
     * Crée une nouvelle réservation.
     */
    public ReservationResponse create(ReservationRequest request) throws SQLException {
        // 1. Validation des champs obligatoires
        validateCreateRequest(request);

        // 2. Vérifier que le client existe
        customerDAO.findById(request.getCustomerId())
                .orElseThrow(() -> new BusinessException("Le client ID " + request.getCustomerId() + " n'existe pas."));

        // 3. Parser les dates
        LocalDate checkIn = parseDate(request.getCheckInDate(), "check-in");
        LocalDate checkOut = parseDate(request.getCheckOutDate(), "check-out");

        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessException("La date de check-out doit être postérieure à la date de check-in.");
        }

        // 4. Vérifier les chambres et calculer la capacité totale
        List<Integer> roomIds = request.getRoomIds();
        int totalCapacity = 0;
        List<BigDecimal> nightlyRates = new ArrayList<>();

        for (int roomId : roomIds) {
            Room room = roomDAO.findById(roomId)
                    .orElseThrow(() -> new BusinessException("La chambre ID " + roomId + " n'existe pas."));

            if (!room.isEnabled()) {
                throw new BusinessException("La chambre " + room.getNumber() + " n'est pas active.");
            }

            if (room.getHousekeepingStatus() == Room.HousekeepingStatus.MAINTENANCE) {
                throw new ConflictException("La chambre " + room.getNumber()
                        + " est en maintenance et ne peut pas être réservée.");
            }

            // Récupérer le prix de base du type de chambre
            RoomType roomType = roomTypeDAO.findById(room.getRoomTypeId())
                    .orElseThrow(() -> new BusinessException("Type de chambre introuvable pour la chambre " + room.getNumber()));

            totalCapacity += roomType.getCapacity();
            nightlyRates.add(roomType.getBasePrice());
        }

        // 5. Vérifier la capacité
        int totalOccupants = (request.getAdults() != null ? request.getAdults() : 1)
                + (request.getChildren() != null ? request.getChildren() : 0);
        if (totalOccupants > totalCapacity) {
            throw new BusinessException("Capacité insuffisante. Les chambres sélectionnées ont une capacité totale de "
                    + totalCapacity + " personnes, mais " + totalOccupants + " occupants sont prévus.");
        }

        // 6. Calculer le montant total
        long numberOfNights = ChronoUnit.DAYS.between(checkIn, checkOut);
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (BigDecimal rate : nightlyRates) {
            totalAmount = totalAmount.add(rate.multiply(BigDecimal.valueOf(numberOfNights)));
        }

        // 7. Générer la référence unique
        String reference = generateReference();

        // 8. Construire l'objet réservation
        Reservation reservation = new Reservation();
        reservation.setReference(reference);
        reservation.setCustomerId(request.getCustomerId());
        reservation.setCreatedByUserId(request.getCreatedByUserId());
        reservation.setCheckInDate(checkIn);
        reservation.setCheckOutDate(checkOut);
        reservation.setStatus(Reservation.Status.CONFIRMED);
        reservation.setAdults(request.getAdults() != null ? request.getAdults() : 1);
        reservation.setChildren(request.getChildren() != null ? request.getChildren() : 0);
        reservation.setTotalAmount(totalAmount);
        reservation.setNotes(request.getNotes());

        // 9. Créer la réservation avec transaction atomique
        // (le DAO vérifie la disponibilité avec SELECT FOR UPDATE)
        try {
            int reservationId = reservationDAO.createWithRooms(reservation, roomIds, nightlyRates);
            return findById(reservationId);
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("CONFLICT:")) {
                throw new ConflictException(e.getMessage().substring("CONFLICT:".length()));
            }
            throw e;
        }
    }

    /**
     * Met à jour une réservation existante (dates, notes, occupants).
     */
    public ReservationResponse update(int id, ReservationRequest request) throws SQLException {
        Reservation existing = reservationDAO.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation", id));

        if (existing.getStatus() == Reservation.Status.CANCELLED
                || existing.getStatus() == Reservation.Status.CHECKED_OUT) {
            throw new BusinessException("Impossible de modifier une réservation au statut " + existing.getStatus() + ".");
        }

        // Parser les nouvelles dates si fournies
        if (request.getCheckInDate() != null) {
            existing.setCheckInDate(parseDate(request.getCheckInDate(), "check-in"));
        }
        if (request.getCheckOutDate() != null) {
            existing.setCheckOutDate(parseDate(request.getCheckOutDate(), "check-out"));
        }

        if (!existing.getCheckOutDate().isAfter(existing.getCheckInDate())) {
            throw new BusinessException("La date de check-out doit être postérieure à la date de check-in.");
        }

        if (request.getAdults() != null) {
            if (request.getAdults() <= 0) {
                throw new BusinessException("Le nombre d'adultes doit être au moins 1.");
            }
            existing.setAdults(request.getAdults());
        }
        if (request.getChildren() != null) {
            existing.setChildren(request.getChildren());
        }
        if (request.getNotes() != null) {
            existing.setNotes(request.getNotes());
        }

        // Recalculer le montant si les dates ont changé
        long numberOfNights = ChronoUnit.DAYS.between(existing.getCheckInDate(), existing.getCheckOutDate());
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (ReservationRoom rr : existing.getRooms()) {
            totalAmount = totalAmount.add(rr.getNightlyRate().multiply(BigDecimal.valueOf(numberOfNights)));
        }
        existing.setTotalAmount(totalAmount);

        reservationDAO.update(existing);
        return findById(id);
    }

    /**
     * Annule une réservation.
     */
    public ReservationResponse cancel(int id) throws SQLException {
        Reservation existing = reservationDAO.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation", id));

        validateStatusTransition(existing.getStatus(), Reservation.Status.CANCELLED);

        existing.setStatus(Reservation.Status.CANCELLED);
        reservationDAO.update(existing);
        return findById(id);
    }

    /**
     * Effectue le check-in d'une réservation.
     */
    public ReservationResponse checkIn(int id) throws SQLException {
        Reservation existing = reservationDAO.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation", id));

        validateStatusTransition(existing.getStatus(), Reservation.Status.CHECKED_IN);

        existing.setStatus(Reservation.Status.CHECKED_IN);
        existing.setActualCheckInAt(LocalDateTime.now());

        reservationDAO.updateStatusWithTransaction(existing);
        return findById(id);
    }

    /**
     * Effectue le check-out d'une réservation.
     * Marque les chambres comme DIRTY via la transaction DAO.
     */
    public ReservationResponse checkOut(int id) throws SQLException {
        Reservation existing = reservationDAO.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation", id));

        validateStatusTransition(existing.getStatus(), Reservation.Status.CHECKED_OUT);

        existing.setStatus(Reservation.Status.CHECKED_OUT);
        existing.setActualCheckOutAt(LocalDateTime.now());

        reservationDAO.updateStatusWithTransaction(existing);
        return findById(id);
    }

    /**
     * Valide les transitions de statut autorisées.
     * - PENDING → CONFIRMED, CANCELLED
     * - CONFIRMED → CHECKED_IN, CANCELLED
     * - CHECKED_IN → CHECKED_OUT
     * - CHECKED_OUT → (terminal)
     * - CANCELLED → (terminal)
     */
    private void validateStatusTransition(Reservation.Status current, Reservation.Status target) {
        boolean valid = switch (current) {
            case PENDING -> target == Reservation.Status.CONFIRMED || target == Reservation.Status.CANCELLED;
            case CONFIRMED -> target == Reservation.Status.CHECKED_IN || target == Reservation.Status.CANCELLED;
            case CHECKED_IN -> target == Reservation.Status.CHECKED_OUT;
            case CHECKED_OUT, CANCELLED -> false;
        };

        if (!valid) {
            throw new BusinessException("Transition de statut invalide : " + current + " → " + target + ".");
        }
    }

    private void validateCreateRequest(ReservationRequest request) {
        if (request.getCustomerId() == null) {
            throw new BusinessException("L'identifiant du client est obligatoire.");
        }
        if (request.getCheckInDate() == null || request.getCheckInDate().isBlank()) {
            throw new BusinessException("La date de check-in est obligatoire.");
        }
        if (request.getCheckOutDate() == null || request.getCheckOutDate().isBlank()) {
            throw new BusinessException("La date de check-out est obligatoire.");
        }
        if (request.getRoomIds() == null || request.getRoomIds().isEmpty()) {
            throw new BusinessException("Au moins une chambre doit être sélectionnée.");
        }
        if (request.getAdults() != null && request.getAdults() <= 0) {
            throw new BusinessException("Le nombre d'adultes doit être au moins 1.");
        }
        if (request.getChildren() != null && request.getChildren() < 0) {
            throw new BusinessException("Le nombre d'enfants ne peut pas être négatif.");
        }
    }

    private LocalDate parseDate(String dateStr, String fieldName) {
        try {
            return LocalDate.parse(dateStr);
        } catch (DateTimeParseException e) {
            throw new BusinessException("Format de date invalide pour " + fieldName
                    + " : '" + dateStr + "'. Format attendu : YYYY-MM-DD.");
        }
    }

    private String generateReference() {
        // Format : RES-XXXXXXXX (8 caractères hex)
        return "RES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private ReservationResponse toResponse(Reservation reservation) {
        ReservationResponse response = new ReservationResponse();
        response.setId(reservation.getId());
        response.setReference(reservation.getReference());
        response.setCustomerId(reservation.getCustomerId());
        response.setCustomerFirstName(reservation.getCustomerFirstName());
        response.setCustomerLastName(reservation.getCustomerLastName());
        response.setCreatedByUserId(reservation.getCreatedByUserId());
        response.setCheckInDate(reservation.getCheckInDate());
        response.setCheckOutDate(reservation.getCheckOutDate());
        response.setActualCheckInAt(reservation.getActualCheckInAt());
        response.setActualCheckOutAt(reservation.getActualCheckOutAt());
        response.setStatus(reservation.getStatus().name());
        response.setAdults(reservation.getAdults());
        response.setChildren(reservation.getChildren());
        response.setTotalAmount(reservation.getTotalAmount());
        response.setNotes(reservation.getNotes());
        response.setCreatedAt(reservation.getCreatedAt());
        response.setUpdatedAt(reservation.getUpdatedAt());

        // Convertir les chambres associées
        List<ReservationResponse.RoomDetail> roomDetails = reservation.getRooms().stream()
                .map(rr -> {
                    ReservationResponse.RoomDetail detail = new ReservationResponse.RoomDetail();
                    detail.setRoomId(rr.getRoomId());
                    detail.setRoomNumber(rr.getRoomNumber());
                    detail.setNightlyRate(rr.getNightlyRate());
                    return detail;
                })
                .collect(Collectors.toList());
        response.setRooms(roomDetails);

        return response;
    }
}
