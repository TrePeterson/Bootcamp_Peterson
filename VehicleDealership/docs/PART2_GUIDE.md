# How the Part 2 classes work together

Think of Ryuk Motors as a front desk, a stockroom, and a filing cabinet. Part 1 handled the stockroom. Part 2 adds the paperwork for customers taking a vehicle home.

## The shared contract

`Contract` is the common form. Every form needs a date, customer name, email, and vehicle. You cannot create a plain `Contract` because it is abstract: you must choose a `SalesContract` or `LeaseContract`.

It declares two questions every real contract must answer:

```java
public abstract BigDecimal getTotalPrice();
public abstract BigDecimal getMonthlyPayment();
```

The parent names the questions. The child classes supply the calculations.

```mermaid
classDiagram
    class Contract {
        <<abstract>>
        +getTotalPrice() BigDecimal
        +getMonthlyPayment() BigDecimal
    }
    Contract <|-- SalesContract
    Contract <|-- LeaseContract
    Contract --> Vehicle : records
    UserInterface --> Contract : creates and reviews
    UserInterface --> Dealership : finds a VIN
    UserInterface --> ContractDataManager : saves
    ContractDataManager --> DealershipFileManager : saves remaining inventory
```

## SalesContract is the purchase form

For the workbook's $995 vehicle:

```text
Vehicle price           995.00
5% tax                   49.75
Recording fee           100.00
Processing fee          295.00
Total                 1,439.75
```

A cash sale has no loan, so `getMonthlyPayment()` returns $0.00. A financed sale uses that total as the amount borrowed. The vehicle's asking price selects the rate and loan length, so this vehicle uses 5.25% annually for 24 months.

At exactly $10,000, the processing fee becomes $495 and financing switches to 4.25% for 48 months. The cutoff is checked before adding fees and tax.

## LeaseContract is the lease form

A lease uses the worksheet's separate rules. For a $31,995 vehicle:

```text
Expected ending value: 31,995 x 50% = 15,997.50
Lease fee:             31,995 x  7% =  2,239.65
Lease total:                       = 18,237.15
Monthly payment at 4% for 36 months =    538.43
```

The assignment explicitly defines the lease total as ending value plus fee. The program uses that formula rather than adding the full vehicle price again.

To check age, subtract the model year from the contract year. A 2023 vehicle on a 2026 contract is three years old and can be leased. A 2022 vehicle on that contract is four years old and cannot.

## Where the monthly payment comes from

The financed total is `P`, monthly interest is `r = annual rate / 12`, and the number of months is `n`:

```text
monthly payment = P x r x (1 + r)^n / ((1 + r)^n - 1)
```

We use decimal arithmetic during the calculation and round the final monthly payment to cents. A 4% annual rate is stored as `0.04`, not `4`. Dividing by 12 turns it into a monthly rate; the percentage itself is not the whole monthly payment.

## Follow menu option 10

1. `UserInterface` asks for a VIN.
2. `Dealership` finds the matching `Vehicle`.
3. The UI collects sale/lease type, date, and customer information. Sales also ask about financing.
4. It creates the appropriate child contract and keeps it in a `Contract` variable.
5. The UI calls the contract's total and payment methods to show the quote. Java runs the appropriate child's override.
6. The user confirms the quote.
7. `ContractDataManager` checks the subtype with `instanceof` and appends the matching record format.
8. `DealershipFileManager` saves an inventory without that vehicle. If this fails, the contract manager attempts to undo the new append.
9. After both saves succeed, the UI shows the updated inventory and confirms completion.

The vehicle is removed for both a sale and a lease, because it is no longer available on the lot.

## The four pillars in this project

| Pillar | Where it appears |
| --- | --- |
| Encapsulation | Fields are private and setters validate values |
| Inheritance | SalesContract and LeaseContract extend Contract |
| Abstraction | Contract is abstract and defines the two pricing methods |
| Polymorphism | The UI asks a Contract for its price and gets the correct subtype's calculation |

Start reading with `Contract`, then `SalesContract`, `LeaseContract`, `ContractDataManager`, and finally `UserInterface.processSellOrLeaseVehicleRequest()`. Focus on each class's responsibility before reading the payment formula.
