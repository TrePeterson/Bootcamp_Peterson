package org.example;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Common customer and vehicle details; each contract type calculates its own prices. */
public abstract class Contract {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("uuuuMMdd")
            .withResolverStyle(ResolverStyle.STRICT);

    private String date;
    private String customerName;
    private String customerEmail;
    private Vehicle vehicleSold;

    public Contract(String date, String customerName, String customerEmail, Vehicle vehicleSold) {
        // Validate directly here: a constructor should not call a subclass's overridable setters.
        this.date = requireDate(date);
        this.customerName = Vehicle.requireText(customerName, "Customer name");
        this.customerEmail = requireEmail(customerEmail);
        this.vehicleSold = copyVehicle(vehicleSold);
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = requireDate(date);
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = Vehicle.requireText(customerName, "Customer name");
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = requireEmail(customerEmail);
    }

    public Vehicle getVehicleSold() {
        // Inventory vehicles are mutable. Return a copy so outside edits cannot change a quote.
        return copyVehicle(vehicleSold);
    }

    public void setVehicleSold(Vehicle vehicleSold) {
        this.vehicleSold = copyVehicle(vehicleSold);
    }

    public abstract BigDecimal getTotalPrice();

    public abstract BigDecimal getMonthlyPayment();

    protected final BigDecimal vehiclePrice() {
        return vehicleSold.getPrice();
    }

    protected static String requireDate(String value) {
        String checked = Vehicle.requireText(value, "Contract date");
        if (!checked.matches("[0-9]{8}")) {
            throw new IllegalArgumentException("Contract date must use YYYYMMDD, such as 20261120.");
        }
        try {
            LocalDate parsed = LocalDate.parse(checked, DATE_FORMAT);
            if (parsed.getYear() < 1) {
                throw new IllegalArgumentException("Contract year must be between 0001 and 9999.");
            }
            return checked;
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Enter a real calendar date in YYYYMMDD format.", exception);
        }
    }

    protected static int contractYear(String date) {
        return LocalDate.parse(requireDate(date), DATE_FORMAT).getYear();
    }

    protected static BigDecimal requireMoney(BigDecimal value, String label) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(label + " must be a nonnegative amount.");
        }
        try {
            return value.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(label + " can have no more than two decimal places.", exception);
        }
    }

    protected static BigDecimal roundedMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static String requireEmail(String value) {
        String checked = Vehicle.requireText(value, "Customer email");
        if (!checked.matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+")) {
            throw new IllegalArgumentException("Enter an email such as name@example.com.");
        }
        return checked;
    }

    protected static Vehicle copyVehicle(Vehicle vehicle) {
        if (vehicle == null) {
            throw new IllegalArgumentException("A contract needs a vehicle.");
        }
        return new Vehicle(vehicle.getVin(), vehicle.getYear(), vehicle.getMake(), vehicle.getModel(),
                vehicle.getVehicleType(), vehicle.getColor(), vehicle.getOdometer(), vehicle.getPrice());
    }
}
