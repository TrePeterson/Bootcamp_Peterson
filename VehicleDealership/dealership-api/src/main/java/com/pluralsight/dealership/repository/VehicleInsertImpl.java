package com.pluralsight.dealership.repository;

import com.pluralsight.dealership.model.Vehicle;
import jakarta.persistence.EntityManager;

public class VehicleInsertImpl implements VehicleInsert {
    private final EntityManager entities;

    public VehicleInsertImpl(EntityManager entities) {
        this.entities = entities;
    }

    @Override
    public void insert(Vehicle vehicle) {
        // The client supplies the VIN. An INSERT lets the primary key reject two creates for it.
        entities.persist(vehicle);
        entities.flush();
    }
}
