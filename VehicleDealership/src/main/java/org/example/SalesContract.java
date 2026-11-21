package org.example;

import java.math.BigDecimal;

/** A cash or financed sale using the workshop's tax, fees, and loan terms. */
public class SalesContract extends Contract {
    private static final BigDecimal PRICE_CUTOFF = new BigDecimal("10000.00");
    private BigDecimal salesTaxAmount;
    private BigDecimal recordingFee;
    private BigDecimal processingFee;
    private boolean finance;

    public SalesContract(String date, String customerName, String customerEmail,
                         Vehicle vehicleSold, boolean finance) {
        super(date, customerName, customerEmail, vehicleSold);
        resetFees();
        this.finance = finance;
    }

    public BigDecimal getSalesTaxAmount() {
        return salesTaxAmount;
    }

    public void setSalesTaxAmount(BigDecimal salesTaxAmount) {
        this.salesTaxAmount = requireMoney(salesTaxAmount, "Sales tax");
    }

    public BigDecimal getRecordingFee() {
        return recordingFee;
    }

    public void setRecordingFee(BigDecimal recordingFee) {
        this.recordingFee = requireMoney(recordingFee, "Recording fee");
    }

    public BigDecimal getProcessingFee() {
        return processingFee;
    }

    public void setProcessingFee(BigDecimal processingFee) {
        this.processingFee = requireMoney(processingFee, "Processing fee");
    }

    public boolean isFinance() {
        return finance;
    }

    public void setFinance(boolean finance) {
        this.finance = finance;
    }

    /** Replacing the vehicle resets all sale fees to the workbook defaults for that vehicle. */
    @Override
    public void setVehicleSold(Vehicle vehicleSold) {
        super.setVehicleSold(vehicleSold);
        resetFees();
    }

    /** Decimal annual rate: 0.0425 means 4.25%. The cutoff uses the vehicle's asking price. */
    public BigDecimal getAnnualInterestRate() {
        return vehiclePrice().compareTo(PRICE_CUTOFF) >= 0
                ? new BigDecimal("0.0425") : new BigDecimal("0.0525");
    }

    public int getLoanTermMonths() {
        return vehiclePrice().compareTo(PRICE_CUTOFF) >= 0 ? 48 : 24;
    }

    @Override
    public BigDecimal getTotalPrice() {
        return vehiclePrice().add(salesTaxAmount).add(recordingFee).add(processingFee);
    }

    @Override
    public BigDecimal getMonthlyPayment() {
        if (!finance) {
            return new BigDecimal("0.00");
        }
        return ContractPayments.monthlyPayment(getTotalPrice(), getAnnualInterestRate(), getLoanTermMonths());
    }

    private void resetFees() {
        salesTaxAmount = roundedMoney(vehiclePrice().multiply(new BigDecimal("0.05")));
        recordingFee = new BigDecimal("100.00");
        processingFee = vehiclePrice().compareTo(PRICE_CUTOFF) < 0
                ? new BigDecimal("295.00") : new BigDecimal("495.00");
    }
}
