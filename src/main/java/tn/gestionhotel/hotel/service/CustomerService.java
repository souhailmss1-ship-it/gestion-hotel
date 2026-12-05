package tn.gestionhotel.hotel.service;

import tn.gestionhotel.hotel.dao.CustomerDAO;
import tn.gestionhotel.hotel.dao.ReservationDAO;
import tn.gestionhotel.hotel.dto.CustomerRequest;
import tn.gestionhotel.hotel.exception.BusinessException;
import tn.gestionhotel.hotel.exception.ConflictException;
import tn.gestionhotel.hotel.exception.ResourceNotFoundException;
import tn.gestionhotel.hotel.model.Customer;
import tn.gestionhotel.hotel.model.Reservation;

import java.sql.SQLException;
import java.util.List;

/**
 * Service métier pour la gestion des clients.
 */
public class CustomerService {

    private final CustomerDAO customerDAO;
    private final ReservationDAO reservationDAO;

    public CustomerService(CustomerDAO customerDAO, ReservationDAO reservationDAO) {
        this.customerDAO = customerDAO;
        this.reservationDAO = reservationDAO;
    }

    /**
     * Récupère tous les clients ou recherche par mot-clé.
     */
    public List<Customer> findAll(String search) throws SQLException {
        if (search != null && !search.isBlank()) {
            return customerDAO.search(search);
        }
        return customerDAO.findAll();
    }

    /**
     * Récupère un client par son ID.
     */
    public Customer findById(int id) throws SQLException {
        return customerDAO.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Client", id));
    }

    /**
     * Crée un nouveau client.
     */
    public Customer create(CustomerRequest request) throws SQLException {
        validateRequest(request);

        if (request.getEmail() != null && !request.getEmail().isBlank()
                && customerDAO.existsByEmail(request.getEmail())) {
            throw new ConflictException("Un client avec l'email '" + request.getEmail() + "' existe déjà.");
        }

        Customer customer = new Customer();
        customer.setFirstName(request.getFirstName().trim());
        customer.setLastName(request.getLastName().trim());
        customer.setEmail(request.getEmail() != null ? request.getEmail().trim() : null);
        customer.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);

        int id = customerDAO.create(customer);
        return customerDAO.findById(id)
                .orElseThrow(() -> new SQLException("Erreur après la création du client."));
    }

    /**
     * Met à jour un client existant.
     */
    public Customer update(int id, CustomerRequest request) throws SQLException {
        Customer existing = findById(id);
        validateRequest(request);

        if (request.getEmail() != null && !request.getEmail().isBlank()
                && customerDAO.existsByEmailExcludingId(request.getEmail(), id)) {
            throw new ConflictException("Un autre client avec l'email '" + request.getEmail() + "' existe déjà.");
        }

        existing.setFirstName(request.getFirstName().trim());
        existing.setLastName(request.getLastName().trim());
        existing.setEmail(request.getEmail() != null ? request.getEmail().trim() : null);
        existing.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);

        customerDAO.update(existing);
        return customerDAO.findById(id)
                .orElseThrow(() -> new SQLException("Erreur après la mise à jour du client."));
    }

    /**
     * Récupère l'historique des réservations d'un client.
     */
    public List<Reservation> getReservationHistory(int customerId) throws SQLException {
        // Vérifier que le client existe
        findById(customerId);
        return reservationDAO.findByCustomerId(customerId);
    }

    private void validateRequest(CustomerRequest request) {
        if (request.getFirstName() == null || request.getFirstName().isBlank()) {
            throw new BusinessException("Le prénom est obligatoire.");
        }
        if (request.getLastName() == null || request.getLastName().isBlank()) {
            throw new BusinessException("Le nom est obligatoire.");
        }
    }
}
