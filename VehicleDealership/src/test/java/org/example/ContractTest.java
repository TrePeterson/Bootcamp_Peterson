package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ContractTest {
    @Test
    void customerDetailsAreTrimmedAndCanBeUpdated() {
        SalesContract contract = sale("20261120", vehicle("995.00"));
        contract.setDate(" 20240229 ");
        contract.setCustomerName("  Tre Peterson  ");
        contract.setCustomerEmail("  tre@example.com  ");

        assertEquals("20240229", contract.getDate());
        assertEquals("Tre Peterson", contract.getCustomerName());
        assertEquals("tre@example.com", contract.getCustomerEmail());
    }

    @ParameterizedTest
    @ValueSource(strings = {"20260229", "20261301", "20260431", "2026112", "2026-11-20", "00000101", "20261120|"})
    void invalidContractDatesCannotBeConstructedOrAssigned(String date) {
        assertThrows(IllegalArgumentException.class, () -> sale(date, vehicle("995.00")));
        SalesContract contract = sale("20261120", vehicle("995.00"));

        assertThrows(IllegalArgumentException.class, () -> contract.setDate(date));
        assertEquals("20261120", contract.getDate());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "no-address", "a@@example.com", "a@example", "a@.example.com",
            "a@example..com", "a b@example.com", "a@example.com|more", "a@example.com\n"})
    void invalidEmailsCannotBeConstructedOrAssigned(String email) {
        assertThrows(IllegalArgumentException.class, () -> new SalesContract("20261120", "Tre", email,
                vehicle("995.00"), false));
        SalesContract contract = sale("20261120", vehicle("995.00"));

        assertThrows(IllegalArgumentException.class, () -> contract.setCustomerEmail(email));
        assertEquals("tre@example.com", contract.getCustomerEmail());
    }

    @Test
    void missingVehicleAndFileBreakingNamesAreRejectedWithoutChangingTheContract() {
        assertThrows(IllegalArgumentException.class, () -> sale("20261120", null));
        SalesContract contract = sale("20261120", vehicle("995.00"));

        assertThrows(IllegalArgumentException.class, () -> contract.setVehicleSold(null));
        assertThrows(IllegalArgumentException.class, () -> contract.setDate(null));
        assertThrows(IllegalArgumentException.class, () -> contract.setCustomerEmail(null));
        assertThrows(IllegalArgumentException.class, () -> contract.setCustomerName("Tre|Other"));
        assertThrows(IllegalArgumentException.class, () -> contract.setCustomerName("Tre\nOther"));
        assertThrows(IllegalArgumentException.class, () -> contract.setCustomerName(" "));
        assertEquals("Tre", contract.getCustomerName());
        assertEquals(new BigDecimal("995.00"), contract.getVehicleSold().getPrice());
    }

    @Test
    void vehicleSnapshotKeepsInventoryAndReturnedCopiesFromChangingAQuote() {
        Vehicle inventoryVehicle = vehicle("995.00");
        SalesContract contract = sale("20261120", inventoryVehicle);

        inventoryVehicle.setPrice(new BigDecimal("50000.00"));
        inventoryVehicle.setMake("Changed");
        Vehicle returnedCopy = contract.getVehicleSold();
        returnedCopy.setPrice(new BigDecimal("100000.00"));
        returnedCopy.setYear(1886);

        assertEquals(new BigDecimal("1439.75"), contract.getTotalPrice());
        assertEquals(new BigDecimal("995.00"), contract.getVehicleSold().getPrice());
        assertEquals("Ford", contract.getVehicleSold().getMake());
        assertEquals(2023, contract.getVehicleSold().getYear());
    }

    private SalesContract sale(String date, Vehicle vehicle) {
        return new SalesContract(date, "Tre", "tre@example.com", vehicle, false);
    }

    private Vehicle vehicle(String price) {
        return new Vehicle(10112, 2023, "Ford", "Explorer", "SUV", "Red", 525123,
                new BigDecimal(price));
    }
}
