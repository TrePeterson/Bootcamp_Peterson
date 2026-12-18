# Ryuk Motors — Sales and Leasing

For the Spring Boot and MySQL workshop, open the [Vehicle REST API](dealership-api/README.md).

Parts 1 and 2 of Tre Peterson's Object-Oriented Car Dealership workshop in one application. This Maven project builds on the Ryuk Motors inventory app with sales contracts, lease contracts, financing calculations, and an append-only contract history. The Death Note-inspired console keeps its crimson, violet, and cool-gray accents.

Open this `VehicleDealership` project for both workshops. Inventory management, sales, and leasing share one menu, one Maven build, and the `org.example` package.

## Run in IntelliJ

1. Open this folder's `pom.xml` as a Maven project.
2. Select JDK 17 or newer.
3. Run `org.example.Program` under `src/main/java`.
4. Set the run configuration's working directory to this project folder, containing `inventory.csv`.

From a terminal with Maven and Java configured:

```text
mvn verify
java -jar target/vehicle-dealership-1.0-SNAPSHOT.jar
```

IntelliJ's Maven tool window can also run **Lifecycle > verify**.

## Menu

| Option | Action |
| --- | --- |
| 1–6 | Search by price, make/model, year, color, mileage, or type |
| 7 | List all available vehicles |
| 8 | Add a vehicle and save inventory |
| 9 | Remove a vehicle and save inventory |
| 10 | Sell or lease a vehicle and record its contract |
| 99 | Exit |

For option **10**, enter a VIN, choose **S** for sale or **L** for lease, enter the contract date and customer information, and choose financing for a sale. Review the itemized price and monthly payment before confirming. Both sales and leases remove the vehicle from available inventory after saving.

Dates accept `YYYY-MM-DD` or `YYYYMMDD`. Press Enter to use today's local date. Dates are saved as `YYYYMMDD`. Type **X** at any form prompt to cancel; no contract is written before confirmation. A missing VIN, invalid input, or ineligible lease never silently removes a vehicle.

## Workshop pricing rules

These are the assignment's simplified calculations. All money uses `BigDecimal`; calculated taxes, fees, and payments round to cents with `HALF_UP`.

| Contract | Calculation |
| --- | --- |
| Sale tax | 5% of the vehicle's asking price |
| Sale recording fee | $100 |
| Sale processing fee | $295 below $10,000; $495 at $10,000 or above |
| Sale total | Vehicle price + tax + recording fee + processing fee |
| Financed sale below $10,000 | 5.25% annual interest, 24 months |
| Financed sale at least $10,000 | 4.25% annual interest, 48 months |
| Cash sale | Monthly payment is $0.00 |
| Lease expected ending value | 50% of the vehicle's asking price |
| Lease fee | 7% of the vehicle's asking price |
| Lease total | Expected ending value + lease fee, as specified by the workbook |
| Lease financing | 4% annual interest, 36 months |

**The asking price determines the $10,000 cutoff**, before tax and fees. Monthly payments finance the calculated contract total using the standard fixed-payment amortization formula. Total price is the amount before financing interest, not the sum of monthly payments.

Lease age is `contract year - vehicle model year`. A vehicle exactly three years old qualifies; a vehicle older than three does not. Eligibility uses the entered contract date, so a historical contract is checked against its historical year. Model years later than the contract year are not rejected by this age-only rule.

## Files and saved records

- `inventory.csv` holds the current dealership and available vehicles.
- `contracts.csv` starts empty. Each completed contract appends one line; previous contracts remain in the file.
- `data/inventory-starter.csv` is a separate starting inventory backup.
- `data/contracts-example.csv` contains the two fictional workbook examples for comparison. It is not loaded into the live contract history.

The contracts file has no header row. Common fields are:

```text
CONTRACT_TYPE|DATE|CUSTOMER_NAME|CUSTOMER_EMAIL|VIN|YEAR|MAKE|MODEL|VEHICLE_TYPE|COLOR|ODOMETER|VEHICLE_PRICE
```

Sales append:

```text
SALES_TAX|RECORDING_FEE|PROCESSING_FEE|TOTAL_PRICE|FINANCE_OPTION|MONTHLY_PAYMENT
```

Leases append:

```text
EXPECTED_ENDING_VALUE|LEASE_FEE|TOTAL_PRICE|MONTHLY_PAYMENT
```

Finance options are `YES` and `NO`; monetary values use two decimal places and no currency symbols. Text fields reject pipes and control characters to keep every contract on one physical line.

The contract manager appends the complete record before saving the reduced inventory. If the inventory save fails, it attempts to restore the contracts file to its original length. The UI adopts the reduced inventory only after both writes succeed. If automatic recovery fails, the session stops and asks you to check the files before retrying.

Run one instance against these files at a time. The two files are not a database transaction: a sudden process or power failure between writes can require manual reconciliation. The app handles reported write failures but does not provide crash recovery or merge external edits.

## Classes and OOP

| Class | Responsibility |
| --- | --- |
| `Program` | Starts the console interface |
| `UserInterface` | Collects input, reviews quotes, and coordinates the requested action |
| `Dealership` | Holds and searches available inventory |
| `Vehicle` | Stores and validates vehicle details |
| `DealershipFileManager` | Loads and saves the inventory file |
| `Contract` | Abstract parent holding the common customer, date, and vehicle information |
| `SalesContract` | Calculates sale fees, totals, and optional loan payments |
| `LeaseContract` | Enforces the lease age rule and calculates lease amounts |
| `ContractPayments` | Shares the fixed-payment loan formula between the two contract types |
| `ContractDataManager` | Appends the appropriate sale or lease record and coordinates storage |

`Contract` declares abstract `getTotalPrice()` and `getMonthlyPayment()` methods. Both child classes override them. The UI uses a `Contract` reference for either type and asks it for its calculated amounts: this is polymorphism. The file manager uses `instanceof` because the workbook requires different saved fields for sales and leases.

Contracts keep a defensive copy of the vehicle so later inventory edits cannot silently change a quote. The workbook's fee setters remain available and validate nonnegative cent amounts. Explicitly replacing a contract's vehicle resets its fees to the defaults for that vehicle; totals and payments are computed from the current contract fields.

See [the Part 2 explanation](docs/PART2_GUIDE.md) for a simple class walkthrough and example calculations.

## A practice demo

Use a copy of the inventory and an empty temporary contracts file if you want to rehearse without changing your working data.

1. Choose **7** to view the available VINs.
2. Choose **10**, VIN **10112**, **S**, date **2026-11-20**, a fictional customer name/email, and **N** for financing. The $995 vehicle has a $1,439.75 sale total and no monthly payment.
3. Confirm with **Y**. Check the appended `SALE` row and verify that VIN 10112 disappears from the inventory, including after restarting.
4. Choose **10**, VIN **50117**, **L**, date **2026-11-20**, and fictional customer information. This 2023 vehicle qualifies at exactly three years old. Its $31,995 asking price produces an $18,237.15 lease total and $538.43 monthly payment.
5. Confirm, restart, and verify that the `LEASE` row remains alongside the earlier sale and that VIN 50117 is unavailable.
6. Try leasing a 2022 vehicle with the same contract date. The app explains the age restriction and keeps the vehicle in stock.

Inventory is fictional demonstration data. To restore it, close the app, back up the current files, and copy the starter inventory over `inventory.csv`. Restore or archive the matching contract history as well so a reset inventory is not mistaken for a continuation of completed transactions.

## Configuration

Pass these as IntelliJ VM options or before `-jar` when running Java:

```text
-Ddealership.color=false
-Ddealership.inventory=C:/path/to/inventory.csv
-Ddealership.contracts=C:/path/to/contracts.csv
```

`NO_COLOR` also disables ANSI colors. Without a contracts override, the contract history sits beside the selected inventory file. Both parent folders must already exist.

## Verification and scope

JUnit tests use temporary files. They cover the original inventory features, sale fee/finance boundaries, lease eligibility, the workbook's example values, contract append behavior, cancellation, invalid input, and simulated storage failures.

Verified on November 20, 2026: `mvn verify` passed all **112 tests**. A separate packaged-JAR run recorded a sale and lease using temporary files, then restarted with both vehicles removed and both contract records preserved.

The required sales/leasing workflow is implemented. The assignment's optional admin menu and purchasable add-ons are not part of this version. The project is prepared locally under the classroom repository; publication is a separate step.
