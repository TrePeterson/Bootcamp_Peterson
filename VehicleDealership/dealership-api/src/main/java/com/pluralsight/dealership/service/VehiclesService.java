package com.pluralsight.dealership.service;

import com.pluralsight.dealership.model.Vehicle;
import com.pluralsight.dealership.model.VehicleRequest;
import com.pluralsight.dealership.model.VehicleSearch;
import com.pluralsight.dealership.repository.VehicleRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class VehiclesService {
    private final VehicleRepository repository;

    public VehiclesService(VehicleRepository repository) {
        this.repository = repository;
    }

    public List<Vehicle> search(VehicleSearch search) {
        return repository.findAll(search.toSpecification(), Sort.by("vin"));
    }

    public Vehicle get(String vin) {
        return repository.findById(vin).orElseThrow(() -> missing(vin));
    }

    @Transactional
    public Vehicle create(VehicleRequest request) {
        if (request.vin() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a VIN to create a vehicle.");
        }
        Vehicle vehicle = new Vehicle(request.vin());
        request.applyTo(vehicle);
        try {
            repository.insert(vehicle);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That VIN is already in use.", exception);
        }
        return vehicle;
    }

    @Transactional
    public Vehicle update(String vin, VehicleRequest request) {
        if (request.vin() != null && !vin.equalsIgnoreCase(request.vin())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The body VIN must match the URL VIN.");
        }
        Vehicle vehicle = repository.findForUpdate(vin).orElseThrow(() -> missing(vin));
        request.applyTo(vehicle);
        return vehicle;
    }

    @Transactional
    public void delete(String vin) {
        Vehicle vehicle = repository.findForUpdate(vin).orElseThrow(() -> missing(vin));
        // A contract FK rolls back both the inventory unlink and the vehicle deletion.
        repository.removeInventoryLink(vehicle.getVin());
        try {
            repository.delete(vehicle);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A related record still needs this vehicle.", exception);
        }
    }

    private static ResponseStatusException missing(String vin) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No vehicle found for VIN " + vin + ".");
    }
}
