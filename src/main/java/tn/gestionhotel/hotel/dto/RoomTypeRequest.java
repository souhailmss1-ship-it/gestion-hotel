package tn.gestionhotel.hotel.dto;

import java.math.BigDecimal;

/**
 * DTO pour les requêtes de création/modification d'un type de chambre.
 */
public class RoomTypeRequest {

    private String name;
    private String description;
    private Integer capacity;
    private BigDecimal basePrice;
    private Boolean enabled;

    public RoomTypeRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
