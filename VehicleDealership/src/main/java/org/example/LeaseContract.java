package org.example;

import java.math.BigDecimal;

/** A workshop lease: ending value plus lease fee, financed for 36 months at 4%. */
public class LeaseContract extends Contract {
    private BigDecimal expectedEndingValue;
    private BigDecimal leaseFee;

    public LeaseContract(String date, String customerName, String customerEmail, Vehicle vehicleSold) {
        super(date, customerName, customerEmail, vehicleSold);
        requireEligibleVehicle(getDate(), getVehicleSold());
        resetFees();
    }

    public BigDecimal getExpectedEndingValue() {
        return expectedEndingValue;
    }

    public void setExpectedEndingValue(BigDecimal expectedEndingValue) {
        this.expectedEndingValue = requireMoney(expectedEndingValue, "Expected ending value");
    }

    public BigDecimal getLeaseFee() {
        return leaseFee;
    }

    public void setLeaseFee(BigDecimal leaseFee) {
        this.leaseFee = requireMoney(leaseFee, "Lease fee");
    }

    @Override
    public void setDate(String date) {
        String checkedDate = requireDate(date);
        requireEligibleVehicle(checkedDate, getVehicleSold());
        super.setDate(checkedDate);
    }

    /** Replacing the vehicle resets the ending value and fee to their default percentages. */
    @Override
    public void setVehicleSold(Vehicle vehicleSold) {
        Vehicle checkedVehicle = copyVehicle(vehicleSold);
        requireEligibleVehicle(getDate(), checkedVehicle);
        super.setVehicleSold(checkedVehicle);
        resetFees();
    }

    public BigDecimal getAnnualInterestRate() {
        return new BigDecimal("0.04");
    }

    public int getLoanTermMonths() {
        return 36;
    }

    @Override
    public BigDecimal getTotalPrice() {
        return expectedEndingValue.add(leaseFee);
    }

    @Override
    public BigDecimal getMonthlyPayment() {
        return ContractPayments.monthlyPayment(getTotalPrice(), getAnnualInterestRate(), getLoanTermMonths());
    }

    private void resetFees() {
        expectedEndingValue = roundedMoney(vehiclePrice().multiply(new BigDecimal("0.50")));
        leaseFee = roundedMoney(vehiclePrice().multiply(new BigDecimal("0.07")));
    }

    private static void requireEligibleVehicle(String date, Vehicle vehicle) {
        if (contractYear(date) - vehicle.getYear() > 3) {
            throw new IllegalArgumentException("Cannot lease a vehicle over 3 years old on the contract date.");
        }
    }
}
