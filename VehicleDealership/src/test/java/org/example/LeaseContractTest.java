package org.example;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class LeaseContractTest {
    @Test
    void leaseMatchesTheWorkbooksHistoricalExampleAndUsesItsDateForAge() {
        LeaseContract contract = lease("20210928", 2021, "31995.00");

        assertEquals(new BigDecimal("15997.50"), contract.getExpectedEndingValue());
        assertEquals(new BigDecimal("2239.65"), contract.getLeaseFee());
        assertEquals(new BigDecimal("18237.15"), contract.getTotalPrice());
        assertEquals(new BigDecimal("538.43"), contract.getMonthlyPayment());
        assertEquals(new BigDecimal("0.04"), contract.getAnnualInterestRate());
        assertEquals(36, contract.getLoanTermMonths());
    }

    @Test
    void exactlyThreeYearsOldIsEligibleAndFourYearsOldIsRejected() {
        assertDoesNotThrow(() -> lease("20261120", 2023, "20000.00"));
        assertThrows(IllegalArgumentException.class, () -> lease("20261120", 2022, "20000.00"));
        assertDoesNotThrow(() -> lease("20261120", 2027, "20000.00"));
    }

    @Test
    void changingTheDateCannotMakeAnExistingLeaseTooOld() {
        LeaseContract contract = lease("20261120", 2023, "20000.00");

        assertThrows(IllegalArgumentException.class, () -> contract.setDate("20270101"));
        assertEquals("20261120", contract.getDate());
        assertEquals(new BigDecimal("11400.00"), contract.getTotalPrice());

        contract.setDate("20260101");
        assertEquals("20260101", contract.getDate());
    }

    @Test
    void changingToAnIneligibleVehicleLeavesTheExistingLeaseAndFeesIntact() {
        LeaseContract contract = lease("20261120", 2023, "20000.00");
        contract.setLeaseFee(new BigDecimal("50.00"));

        assertThrows(IllegalArgumentException.class, () -> contract.setVehicleSold(vehicle(2022, "5000.00")));
        assertThrows(IllegalArgumentException.class, () -> contract.setVehicleSold(null));
        assertEquals(2023, contract.getVehicleSold().getYear());
        assertEquals(new BigDecimal("20000.00"), contract.getVehicleSold().getPrice());
        assertEquals(new BigDecimal("50.00"), contract.getLeaseFee());
    }

    @Test
    void eligibleReplacementResetsPercentagesAndTakesADefensiveCopy() {
        LeaseContract contract = lease("20261120", 2023, "20000.00");
        contract.setLeaseFee(new BigDecimal("50.00"));
        Vehicle replacement = vehicle(2026, "31995.00");
        contract.setVehicleSold(replacement);
        replacement.setYear(1990);
        replacement.setPrice(BigDecimal.ZERO);

        assertEquals(2026, contract.getVehicleSold().getYear());
        assertEquals(new BigDecimal("15997.50"), contract.getExpectedEndingValue());
        assertEquals(new BigDecimal("2239.65"), contract.getLeaseFee());
        assertEquals(new BigDecimal("538.43"), contract.getMonthlyPayment());
    }

    @Test
    void zeroPriceLeaseHasZeroTotalAndPaymentAndFractionalCentsRoundHalfUp() {
        LeaseContract freeVehicle = lease("20261120", 2026, "0.00");
        assertEquals(new BigDecimal("0.00"), freeVehicle.getTotalPrice());
        assertEquals(new BigDecimal("0.00"), freeVehicle.getMonthlyPayment());

        LeaseContract fractionalCents = lease("20261120", 2026, "0.01");
        assertEquals(new BigDecimal("0.01"), fractionalCents.getExpectedEndingValue());
        assertEquals(new BigDecimal("0.00"), fractionalCents.getLeaseFee());
        assertEquals(new BigDecimal("0.01"), fractionalCents.getTotalPrice());
    }

    @Test
    void validatedFeeSettersUpdateComputedTotalsAndPayments() {
        LeaseContract contract = lease("20261120", 2026, "31995.00");
        contract.setExpectedEndingValue(new BigDecimal("10000.00"));
        contract.setLeaseFee(new BigDecimal("1400.00"));

        assertEquals(new BigDecimal("11400.00"), contract.getTotalPrice());
        assertTrue(contract.getMonthlyPayment().compareTo(new BigDecimal("538.43")) < 0);
        assertThrows(IllegalArgumentException.class, () -> contract.setExpectedEndingValue(new BigDecimal("-1")));
        assertThrows(IllegalArgumentException.class, () -> contract.setLeaseFee(new BigDecimal("1.001")));
        assertThrows(IllegalArgumentException.class, () -> contract.setLeaseFee(null));
        assertEquals(new BigDecimal("10000.00"), contract.getExpectedEndingValue());
        assertEquals(new BigDecimal("1400.00"), contract.getLeaseFee());
    }

    private LeaseContract lease(String date, int year, String price) {
        return new LeaseContract(date, "Zachary Westly", "zach@example.com", vehicle(year, price));
    }

    private Vehicle vehicle(int year, String price) {
        return new Vehicle(37846, year, "Chevrolet", "Silverado", "truck", "Black", 2750,
                new BigDecimal(price));
    }
}
