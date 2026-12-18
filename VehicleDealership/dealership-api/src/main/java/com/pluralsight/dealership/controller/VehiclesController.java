package com.pluralsight.dealership.controller;

import com.pluralsight.dealership.model.Vehicle;
import com.pluralsight.dealership.model.VehicleRequest;
import com.pluralsight.dealership.model.VehicleSearch;
import com.pluralsight.dealership.service.VehiclesService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
public class VehiclesController {
    private final VehiclesService service;

    public VehiclesController(VehiclesService service) {
        this.service = service;
    }

    @GetMapping
    public List<Vehicle> search(@Valid @ModelAttribute VehicleSearch filters) {
        return service.search(filters);
    }

    @GetMapping("/{vin}")
    public Vehicle get(@PathVariable String vin) {
        return service.get(vin);
    }

    @PostMapping
    public ResponseEntity<Vehicle> create(@Valid @RequestBody VehicleRequest request) {
        Vehicle vehicle = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment(vehicle.getVin()).build().toUri();
        return ResponseEntity.created(location).body(vehicle);
    }

    @PutMapping("/{vin}")
    public Vehicle update(@PathVariable String vin, @Valid @RequestBody VehicleRequest request) {
        return service.update(vin, request);
    }

    @DeleteMapping("/{vin}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String vin) {
        service.delete(vin);
    }
}
