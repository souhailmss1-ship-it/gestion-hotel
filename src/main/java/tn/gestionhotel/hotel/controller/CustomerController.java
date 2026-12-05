package tn.gestionhotel.hotel.controller;

import tn.gestionhotel.hotel.dto.CustomerRequest;
import tn.gestionhotel.hotel.model.Customer;
import tn.gestionhotel.hotel.model.Reservation;
import tn.gestionhotel.hotel.service.CustomerService;

import java.sql.SQLException;
import java.util.List;

/**
 * Contrôleur pour les endpoints des clients.
 * Délègue la logique métier au CustomerService.
 */
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    /** GET /api/v1/customers ou GET /api/v1/customers?search=... */
    public List<Customer> getAll(String search) throws SQLException {
        return customerService.findAll(search);
    }

    /** GET /api/v1/customers/{id} */
    public Customer getById(int id) throws SQLException {
        return customerService.findById(id);
    }

    /** POST /api/v1/customers */
    public Customer create(CustomerRequest request) throws SQLException {
        return customerService.create(request);
    }

    /** PUT /api/v1/customers/{id} */
    public Customer update(int id, CustomerRequest request) throws SQLException {
        return customerService.update(id, request);
    }

    /** GET /api/v1/customers/{id}/reservations */
    public List<Reservation> getReservationHistory(int customerId) throws SQLException {
        return customerService.getReservationHistory(customerId);
    }
}
