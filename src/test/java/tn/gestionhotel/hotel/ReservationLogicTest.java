package tn.gestionhotel.hotel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.gestionhotel.hotel.model.Reservation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Tests unitaires des règles métier de réservation")
class ReservationLogicTest {

    /**
     * Règle imposée :
     * existingCheckIn < newCheckOut && existingCheckOut > newCheckIn
     * Le check-out est exclusif : une chambre libérée le 22 peut être réservée à partir du 22.
     */
    private boolean isOverlapping(LocalDate existingCheckIn, LocalDate existingCheckOut,
                                  LocalDate newCheckIn, LocalDate newCheckOut) {
        return existingCheckIn.isBefore(newCheckOut) && existingCheckOut.isAfter(newCheckIn);
    }

    @Test
    @DisplayName("Chevauchement partiel début : doit détecter un conflit")
    void testOverlapPartialStart() {
        LocalDate existingIn = LocalDate.of(2026, 6, 10);
        LocalDate existingOut = LocalDate.of(2026, 6, 15);

        LocalDate newIn = LocalDate.of(2026, 6, 8);
        LocalDate newOut = LocalDate.of(2026, 6, 12);

        assertTrue(isOverlapping(existingIn, existingOut, newIn, newOut));
    }

    @Test
    @DisplayName("Chevauchement complet intérieur : doit détecter un conflit")
    void testOverlapFullInside() {
        LocalDate existingIn = LocalDate.of(2026, 6, 10);
        LocalDate existingOut = LocalDate.of(2026, 6, 20);

        LocalDate newIn = LocalDate.of(2026, 6, 12);
        LocalDate newOut = LocalDate.of(2026, 6, 18);

        assertTrue(isOverlapping(existingIn, existingOut, newIn, newOut));
    }

    @Test
    @DisplayName("Dates consécutives (Check-out exclusif) : NE doit PAS détecter de conflit")
    void testConsecutiveDatesCheckOutExclusive() {
        // Réservation 1 : du 10 au 22
        LocalDate existingIn = LocalDate.of(2026, 6, 10);
        LocalDate existingOut = LocalDate.of(2026, 6, 22);

        // Réservation 2 : arrive le 22 (jour de libération) et part le 25
        LocalDate newIn = LocalDate.of(2026, 6, 22);
        LocalDate newOut = LocalDate.of(2026, 6, 25);

        assertFalse(isOverlapping(existingIn, existingOut, newIn, newOut),
                "Une chambre libérée le 22 doit pouvoir être réservée à partir du 22");
    }

    @Test
    @DisplayName("Périodes totalement disjointes : aucun conflit")
    void testDisjointPeriods() {
        LocalDate existingIn = LocalDate.of(2026, 6, 10);
        LocalDate existingOut = LocalDate.of(2026, 6, 15);

        LocalDate newIn = LocalDate.of(2026, 6, 20);
        LocalDate newOut = LocalDate.of(2026, 6, 25);

        assertFalse(isOverlapping(existingIn, existingOut, newIn, newOut));
    }

    @Test
    @DisplayName("Calcul du montant total multi-chambres avec BigDecimal")
    void testTotalAmountCalculation() {
        LocalDate checkIn = LocalDate.of(2026, 7, 1);
        LocalDate checkOut = LocalDate.of(2026, 7, 5); // 4 nuits
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        assertEquals(4, nights);

        BigDecimal room1Rate = new BigDecimal("100.00"); // Standard
        BigDecimal room2Rate = new BigDecimal("180.00"); // Deluxe

        BigDecimal total = room1Rate.multiply(BigDecimal.valueOf(nights))
                .add(room2Rate.multiply(BigDecimal.valueOf(nights)));

        // (100 * 4) + (180 * 4) = 400 + 720 = 1120.00
        assertEquals(new BigDecimal("1120.00"), total);
    }

    @Test
    @DisplayName("Validation des statuts de réservation valides et terminaux")
    void testStatusTransitions() {
        // PENDING -> CONFIRMED ou CANCELLED
        assertTrue(isValidTransition(Reservation.Status.PENDING, Reservation.Status.CONFIRMED));
        assertTrue(isValidTransition(Reservation.Status.PENDING, Reservation.Status.CANCELLED));
        assertFalse(isValidTransition(Reservation.Status.PENDING, Reservation.Status.CHECKED_IN));

        // CONFIRMED -> CHECKED_IN ou CANCELLED
        assertTrue(isValidTransition(Reservation.Status.CONFIRMED, Reservation.Status.CHECKED_IN));
        assertTrue(isValidTransition(Reservation.Status.CONFIRMED, Reservation.Status.CANCELLED));
        assertFalse(isValidTransition(Reservation.Status.CONFIRMED, Reservation.Status.CHECKED_OUT));

        // CHECKED_IN -> CHECKED_OUT
        assertTrue(isValidTransition(Reservation.Status.CHECKED_IN, Reservation.Status.CHECKED_OUT));
        assertFalse(isValidTransition(Reservation.Status.CHECKED_IN, Reservation.Status.CANCELLED));

        // CANCELLED et CHECKED_OUT sont terminaux
        assertFalse(isValidTransition(Reservation.Status.CANCELLED, Reservation.Status.CONFIRMED));
        assertFalse(isValidTransition(Reservation.Status.CHECKED_OUT, Reservation.Status.CHECKED_IN));
    }

    private boolean isValidTransition(Reservation.Status current, Reservation.Status target) {
        return switch (current) {
            case PENDING -> target == Reservation.Status.CONFIRMED || target == Reservation.Status.CANCELLED;
            case CONFIRMED -> target == Reservation.Status.CHECKED_IN || target == Reservation.Status.CANCELLED;
            case CHECKED_IN -> target == Reservation.Status.CHECKED_OUT;
            case CHECKED_OUT, CANCELLED -> false;
        };
    }
}
