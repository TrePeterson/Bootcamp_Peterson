package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class SalesContractTest {
    @Test
    void cashSaleMatchesTheWorkbookExample() {
        SalesContract contract = sale("995.00", false);

        assertEquals(new BigDecimal("49.75"), contract.getSalesTaxAmount());
        assertEquals(new BigDecimal("100.00"), contract.getRecordingFee());
        assertEquals(new BigDecimal("295.00"), contract.getProcessingFee());
        assertEquals(new BigDecimal("1439.75"), contract.getTotalPrice());
        assertEquals(new BigDecimal("0.00"), contract.getMonthlyPayment());
        assertFalse(contract.isFinance());
    }

    @ParameterizedTest
    @CsvSource({
            "9999.99,295.00,0.0525,24,10894.99,479.20",
            "10000.00,495.00,0.0425,48,11095.00,251.76",
            "10000.01,495.00,0.0425,48,11095.01,251.76"
    })
    void askingPriceControlsFeesAndLoanTermsIncludingTheExactCutoff(String price, String fee, String rate,
                                                                 int months, String total, String payment) {
        SalesContract contract = sale(price, true);

        assertEquals(new BigDecimal(fee), contract.getProcessingFee());
        assertEquals(new BigDecimal(rate), contract.getAnnualInterestRate());
        assertEquals(months, contract.getLoanTermMonths());
        assertEquals(new BigDecimal(total), contract.getTotalPrice());
        assertEquals(new BigDecimal(payment), contract.getMonthlyPayment());
    }

    @Test
    void switchingFinanceOffAndOnChangesPaymentWithoutChangingTheTotal() {
        SalesContract contract = sale("10000.00", true);
        contract.setFinance(false);

        assertEquals(new BigDecimal("0.00"), contract.getMonthlyPayment());
        assertEquals(new BigDecimal("11095.00"), contract.getTotalPrice());

        contract.setFinance(true);
        assertEquals(new BigDecimal("251.76"), contract.getMonthlyPayment());
    }

    @Test
    void taxRoundsHalfUpToCentsAndZeroPriceStillHasSaleFees() {
        assertEquals(new BigDecimal("0.01"), sale("0.10", false).getSalesTaxAmount());
        assertEquals(new BigDecimal("395.11"), sale("0.10", false).getTotalPrice());

        SalesContract freeVehicle = sale("0.00", true);
        assertEquals(new BigDecimal("395.00"), freeVehicle.getTotalPrice());
        assertEquals(new BigDecimal("17.37"), freeVehicle.getMonthlyPayment());
    }

    @Test
    void feeSettersFeedComputedTotalsAndPaymentWithoutCachedValues() {
        SalesContract contract = sale("10000.00", true);
        contract.setSalesTaxAmount(new BigDecimal("0"));
        contract.setRecordingFee(new BigDecimal("0"));
        contract.setProcessingFee(new BigDecimal("0"));

        assertEquals(new BigDecimal("10000.00"), contract.getTotalPrice());
        assertTrue(contract.getMonthlyPayment().compareTo(new BigDecimal("251.76")) < 0);
        contract.setFinance(false);
        assertEquals(new BigDecimal("0.00"), contract.getMonthlyPayment());
    }

    @Test
    void invalidFeesLeaveTheLastValidAmountsIntact() {
        SalesContract contract = sale("10000.00", true);

        assertThrows(IllegalArgumentException.class, () -> contract.setSalesTaxAmount(new BigDecimal("-1")));
        assertThrows(IllegalArgumentException.class, () -> contract.setRecordingFee(new BigDecimal("1.001")));
        assertThrows(IllegalArgumentException.class, () -> contract.setProcessingFee(null));
        assertEquals(new BigDecimal("500.00"), contract.getSalesTaxAmount());
        assertEquals(new BigDecimal("100.00"), contract.getRecordingFee());
        assertEquals(new BigDecimal("495.00"), contract.getProcessingFee());
    }

    @Test
    void replacingTheVehicleRestoresDefaultFeesAndUsesItsLoanBracket() {
        SalesContract contract = sale("10000.00", true);
        contract.setRecordingFee(new BigDecimal("50.00"));
        contract.setVehicleSold(vehicle("995.00"));

        assertEquals(new BigDecimal("49.75"), contract.getSalesTaxAmount());
        assertEquals(new BigDecimal("100.00"), contract.getRecordingFee());
        assertEquals(new BigDecimal("295.00"), contract.getProcessingFee());
        assertEquals(new BigDecimal("1439.75"), contract.getTotalPrice());
        assertEquals(24, contract.getLoanTermMonths());
        assertEquals(new BigDecimal("0.0525"), contract.getAnnualInterestRate());
    }

    private SalesContract sale(String price, boolean finance) {
        return new SalesContract("20261120", "Tre Peterson", "tre@example.com", vehicle(price), finance);
    }

    private Vehicle vehicle(String price) {
        return new Vehicle(10112, 2023, "Ford", "Explorer", "SUV", "Red", 50000,
                new BigDecimal(price));
    }
}
