package com.pluralsight.dealership.model;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record VehicleRequest(
        @Pattern(regexp = "[A-Za-z0-9]{1,17}", message = "must contain 1 to 17 letters or digits") String vin,
        @NotNull @Min(1886) @Max(9999) Integer year,
        @NotBlank @Size(max = 30) String make,
        @NotBlank @Size(max = 30) String model,
        @Size(max = 30) String vehicleType,
        @Size(max = 20) String color,
        @PositiveOrZero Integer mileage,
        @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal price,
        Boolean sold
) {
    public void applyTo(Vehicle vehicle) {
        vehicle.setYear(year);
        vehicle.setMake(make.strip());
        vehicle.setModel(model.strip());
        vehicle.setVehicleType(vehicleType == null ? null : vehicleType.strip());
        vehicle.setColor(color == null ? null : color.strip());
        vehicle.setMileage(mileage);
        vehicle.setPrice(price);
        vehicle.setSold(Boolean.TRUE.equals(sold));
    }
}
