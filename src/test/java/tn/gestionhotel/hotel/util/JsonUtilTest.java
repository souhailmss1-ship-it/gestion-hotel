package tn.gestionhotel.hotel.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.gestionhotel.hotel.dto.ErrorResponse;
import tn.gestionhotel.hotel.dto.RoomResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Tests unitaires pour JsonUtil")
class JsonUtilTest {

    @Test
    @DisplayName("Sérialisation et désérialisation de LocalDate")
    void testLocalDateSerialization() {
        LocalDate date = LocalDate.of(2026, 6, 15);
        String json = JsonUtil.toJson(date);

        assertNotNull(json);
        assertTrue(json.contains("2026-06-15"));

        LocalDate deserialized = JsonUtil.fromJson(json, LocalDate.class);
        assertEquals(date, deserialized);
    }

    @Test
    @DisplayName("Sérialisation et désérialisation de LocalDateTime")
    void testLocalDateTimeSerialization() {
        LocalDateTime dt = LocalDateTime.of(2026, 6, 15, 14, 30, 0);
        String json = JsonUtil.toJson(dt);

        assertNotNull(json);
        assertTrue(json.contains("2026-06-15T14:30:00"));

        LocalDateTime deserialized = JsonUtil.fromJson(json, LocalDateTime.class);
        assertEquals(dt, deserialized);
    }

    @Test
    @DisplayName("Sérialisation et désérialisation d'un DTO RoomResponse")
    void testRoomResponseSerialization() {
        RoomResponse room = new RoomResponse();
        room.setId(101);
        room.setNumber("A101");
        room.setFloor(1);
        room.setRoomTypeId(1);
        room.setRoomTypeName("Deluxe");
        room.setBasePrice(new BigDecimal("180.00"));
        room.setHousekeepingStatus("CLEAN");
        room.setEnabled(true);
        room.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        room.setUpdatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));

        String json = JsonUtil.toJson(room);
        assertNotNull(json);
        assertTrue(json.contains("A101"));
        assertTrue(json.contains("Deluxe"));

        RoomResponse deserialized = JsonUtil.fromJson(json, RoomResponse.class);
        assertEquals("A101", deserialized.getNumber());
        assertEquals(1, deserialized.getFloor());
        assertEquals("CLEAN", deserialized.getHousekeepingStatus());
        assertEquals(new BigDecimal("180.00"), deserialized.getBasePrice());
    }

    @Test
    @DisplayName("Sérialisation d'une réponse d'erreur")
    void testErrorResponseSerialization() {
        ErrorResponse error = new ErrorResponse(404, "Not Found", "Chambre introuvable");
        String json = JsonUtil.toJson(error);

        assertTrue(json.contains("404"));
        assertTrue(json.contains("Not Found"));
        assertTrue(json.contains("Chambre introuvable"));
    }
}
