package tn.gestionhotel.hotel.router;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import tn.gestionhotel.hotel.controller.*;
import tn.gestionhotel.hotel.dto.*;
import tn.gestionhotel.hotel.exception.*;
import tn.gestionhotel.hotel.model.User;
import tn.gestionhotel.hotel.service.AuthService;
import tn.gestionhotel.hotel.util.JsonUtil;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;

/**
 * Routeur central de l'API REST.
 * Analyse les URL et méthodes HTTP, lit le corps JSON,
 * appelle les contrôleurs et retourne les réponses.
 */
public class Router implements HttpHandler {

    private final RoomController roomController;
    private final RoomTypeController roomTypeController;
    private final CustomerController customerController;
    private final ReservationController reservationController;
    private final DashboardController dashboardController;
    private final AuthController authController;
    private final AuthService authService;

    public Router(RoomController roomController,
                  RoomTypeController roomTypeController,
                  CustomerController customerController,
                  ReservationController reservationController,
                  DashboardController dashboardController,
                  AuthController authController,
                  AuthService authService) {
        this.roomController = roomController;
        this.roomTypeController = roomTypeController;
        this.customerController = customerController;
        this.reservationController = reservationController;
        this.dashboardController = dashboardController;
        this.authController = authController;
        this.authService = authService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        // Headers CORS pour le développement
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");

        // Pré-requête CORS
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();
        Map<String, String> queryParams = parseQueryParams(exchange.getRequestURI());

        try {
            route(exchange, method, path, queryParams);
        } catch (ResourceNotFoundException e) {
            sendError(exchange, 404, "Not Found", e.getMessage());
        } catch (BusinessException e) {
            sendError(exchange, 400, "Bad Request", e.getMessage());
        } catch (ConflictException e) {
            sendError(exchange, 409, "Conflict", e.getMessage());
        } catch (UnauthorizedException e) {
            sendError(exchange, 401, "Unauthorized", e.getMessage());
        } catch (ForbiddenException e) {
            sendError(exchange, 403, "Forbidden", e.getMessage());
        } catch (SQLException e) {
            System.err.println("Erreur SQL : " + e.getMessage());
            sendError(exchange, 500, "Internal Server Error", "Une erreur interne est survenue.");
        } catch (Exception e) {
            System.err.println("Erreur inattendue : " + e.getMessage());
            e.printStackTrace();
            sendError(exchange, 500, "Internal Server Error", "Une erreur inattendue est survenue.");
        }
    }

    private void route(HttpExchange exchange, String method, String path,
                       Map<String, String> queryParams) throws Exception {

        // --- Health Check ---
        if (path.equals("/api/v1/health") && method.equals("GET")) {
            sendJson(exchange, 200, Map.of("status", "UP", "message", "Hotel Management API is running"));
            return;
        }

        // --- Authentification (pas de token requis) ---
        if (path.equals("/api/v1/auth/login") && method.equals("POST")) {
            LoginRequest request = readBody(exchange, LoginRequest.class);
            LoginResponse response = authController.login(request);
            sendJson(exchange, 200, response);
            return;
        }

        if (path.equals("/api/v1/auth/logout") && method.equals("POST")) {
            String token = extractToken(exchange);
            authController.logout(token);
            sendJson(exchange, 200, Map.of("message", "Déconnexion réussie."));
            return;
        }

        // --- Routes protégées : vérifier l'authentification ---
        // L'authentification est optionnelle pour le moment (peut être activée)
        String token = extractToken(exchange);
        User currentUser = (token != null) ? authService.getUserFromToken(token) : null;

        // --- Types de chambres ---
        if (path.equals("/api/v1/room-types")) {
            switch (method) {
                case "GET" -> sendJson(exchange, 200, roomTypeController.getAll());
                case "POST" -> {
                    RoomTypeRequest request = readBody(exchange, RoomTypeRequest.class);
                    sendJson(exchange, 201, roomTypeController.create(request));
                }
                default -> sendMethodNotAllowed(exchange);
            }
            return;
        }

        if (path.matches("/api/v1/room-types/\\d+")) {
            int id = extractId(path);
            if (method.equals("PUT")) {
                RoomTypeRequest request = readBody(exchange, RoomTypeRequest.class);
                sendJson(exchange, 200, roomTypeController.update(id, request));
            } else {
                sendMethodNotAllowed(exchange);
            }
            return;
        }

        // --- Chambres ---
        if (path.equals("/api/v1/rooms/availability") && method.equals("GET")) {
            String checkInStr = queryParams.get("checkIn");
            String checkOutStr = queryParams.get("checkOut");

            if (checkInStr == null || checkOutStr == null) {
                throw new BusinessException("Les paramètres checkIn et checkOut sont obligatoires.");
            }

            try {
                LocalDate checkIn = LocalDate.parse(checkInStr);
                LocalDate checkOut = LocalDate.parse(checkOutStr);
                sendJson(exchange, 200, roomController.getAvailable(checkIn, checkOut));
            } catch (DateTimeParseException e) {
                throw new BusinessException("Format de date invalide. Utilisez YYYY-MM-DD.");
            }
            return;
        }

        if (path.equals("/api/v1/rooms")) {
            switch (method) {
                case "GET" -> sendJson(exchange, 200, roomController.getAll());
                case "POST" -> {
                    RoomRequest request = readBody(exchange, RoomRequest.class);
                    sendJson(exchange, 201, roomController.create(request));
                }
                default -> sendMethodNotAllowed(exchange);
            }
            return;
        }

        if (path.matches("/api/v1/rooms/\\d+")) {
            int id = extractId(path);
            switch (method) {
                case "GET" -> sendJson(exchange, 200, roomController.getById(id));
                case "PUT" -> {
                    RoomRequest request = readBody(exchange, RoomRequest.class);
                    sendJson(exchange, 200, roomController.update(id, request));
                }
                case "DELETE" -> {
                    roomController.disable(id);
                    exchange.sendResponseHeaders(204, -1);
                    exchange.close();
                }
                default -> sendMethodNotAllowed(exchange);
            }
            return;
        }

        // --- Clients ---
        if (path.equals("/api/v1/customers")) {
            switch (method) {
                case "GET" -> {
                    String search = queryParams.get("search");
                    sendJson(exchange, 200, customerController.getAll(search));
                }
                case "POST" -> {
                    CustomerRequest request = readBody(exchange, CustomerRequest.class);
                    sendJson(exchange, 201, customerController.create(request));
                }
                default -> sendMethodNotAllowed(exchange);
            }
            return;
        }

        if (path.matches("/api/v1/customers/\\d+/reservations")) {
            int customerId = extractIdAtPosition(path, 3);
            if (method.equals("GET")) {
                sendJson(exchange, 200, customerController.getReservationHistory(customerId));
            } else {
                sendMethodNotAllowed(exchange);
            }
            return;
        }

        if (path.matches("/api/v1/customers/\\d+")) {
            int id = extractId(path);
            switch (method) {
                case "GET" -> sendJson(exchange, 200, customerController.getById(id));
                case "PUT" -> {
                    CustomerRequest request = readBody(exchange, CustomerRequest.class);
                    sendJson(exchange, 200, customerController.update(id, request));
                }
                default -> sendMethodNotAllowed(exchange);
            }
            return;
        }

        // --- Réservations ---
        if (path.matches("/api/v1/reservations/\\d+/cancel")) {
            int id = extractIdAtPosition(path, 3);
            if (method.equals("POST")) {
                sendJson(exchange, 200, reservationController.cancel(id));
            } else {
                sendMethodNotAllowed(exchange);
            }
            return;
        }

        if (path.matches("/api/v1/reservations/\\d+/check-in")) {
            int id = extractIdAtPosition(path, 3);
            if (method.equals("POST")) {
                sendJson(exchange, 200, reservationController.checkIn(id));
            } else {
                sendMethodNotAllowed(exchange);
            }
            return;
        }

        if (path.matches("/api/v1/reservations/\\d+/check-out")) {
            int id = extractIdAtPosition(path, 3);
            if (method.equals("POST")) {
                sendJson(exchange, 200, reservationController.checkOut(id));
            } else {
                sendMethodNotAllowed(exchange);
            }
            return;
        }

        if (path.equals("/api/v1/reservations")) {
            switch (method) {
                case "GET" -> {
                    String statusFilter = queryParams.get("status");
                    sendJson(exchange, 200, reservationController.getAll(statusFilter));
                }
                case "POST" -> {
                    ReservationRequest request = readBody(exchange, ReservationRequest.class);
                    sendJson(exchange, 201, reservationController.create(request));
                }
                default -> sendMethodNotAllowed(exchange);
            }
            return;
        }

        if (path.matches("/api/v1/reservations/\\d+")) {
            int id = extractId(path);
            switch (method) {
                case "GET" -> sendJson(exchange, 200, reservationController.getById(id));
                case "PUT" -> {
                    ReservationRequest request = readBody(exchange, ReservationRequest.class);
                    sendJson(exchange, 200, reservationController.update(id, request));
                }
                default -> sendMethodNotAllowed(exchange);
            }
            return;
        }

        // --- Dashboard ---
        if (path.equals("/api/v1/dashboard/summary") && method.equals("GET")) {
            sendJson(exchange, 200, dashboardController.getSummary());
            return;
        }

        // --- Route non trouvée ---
        sendError(exchange, 404, "Not Found", "Endpoint non trouvé : " + method + " " + path);
    }

    // === Méthodes utilitaires ===

    private <T> T readBody(HttpExchange exchange, Class<T> clazz) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            if (body.isBlank()) {
                throw new BusinessException("Le corps de la requête est vide.");
            }
            T result = JsonUtil.fromJson(body, clazz);
            if (result == null) {
                throw new BusinessException("Le corps de la requête est invalide.");
            }
            return result;
        }
    }

    private void sendJson(HttpExchange exchange, int statusCode, Object body) throws IOException {
        String json = JsonUtil.toJson(body);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void sendError(HttpExchange exchange, int statusCode, String error, String message) throws IOException {
        ErrorResponse errorResponse = new ErrorResponse(statusCode, error, message);
        sendJson(exchange, statusCode, errorResponse);
    }

    private void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        sendError(exchange, 405, "Method Not Allowed",
                "La méthode " + exchange.getRequestMethod() + " n'est pas autorisée pour cet endpoint.");
    }

    private int extractId(String path) {
        String[] parts = path.split("/");
        return Integer.parseInt(parts[parts.length - 1]);
    }

    private int extractIdAtPosition(String path, int segmentIndex) {
        String[] parts = path.split("/");
        // /api/v1/resource/{id}/action → parts = ["", "api", "v1", "resource", "{id}", "action"]
        // segmentIndex 3 correspond à parts[4]
        return Integer.parseInt(parts[segmentIndex + 1]);
    }

    private Map<String, String> parseQueryParams(URI uri) {
        Map<String, String> params = new HashMap<>();
        String query = uri.getQuery();
        if (query != null && !query.isEmpty()) {
            for (String param : query.split("&")) {
                String[] keyValue = param.split("=", 2);
                if (keyValue.length == 2) {
                    params.put(keyValue[0], keyValue[1]);
                }
            }
        }
        return params;
    }

    private String extractToken(HttpExchange exchange) {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }
}
