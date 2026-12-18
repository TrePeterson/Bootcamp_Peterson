package com.pluralsight.dealership.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "vehicles")
public class Vehicle {
    @Id
    @Column(name = "VIN", length = 17)
    private String vin;
    @Column(name = "`year`", nullable = false)
    private Integer year;
    @Column(nullable = false, length = 30)
    private String make;
    @Column(nullable = false, length = 30)
    private String model;
    @Column(name = "vehicle_type", length = 30)
    private String vehicleType;
    @Column(length = 20)
    private String color;
    private Integer mileage;
    @Column(precision = 10, scale = 2)
    private BigDecimal price;
    @Column(name = "SOLD")
    private Boolean sold;

    protected Vehicle() {
    }

    public Vehicle(String vin) {
        this.vin = vin;
    }

    public String getVin() {
        return vin;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public String getMake() {
        return make;
    }

    public void setMake(String make) {
        this.make = make;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public Integer getMileage() {
        return mileage;
    }

    public void setMileage(Integer mileage) {
        this.mileage = mileage;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Boolean getSold() {
        return sold;
    }

    public void setSold(Boolean sold) {
        this.sold = sold;
    }
}
