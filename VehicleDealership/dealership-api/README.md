# Car Dealership Vehicle API

This Spring Boot API searches and manages the vehicles in Tre Peterson's MySQL dealership database. It uses the text VIN as the vehicle identifier. The sample inventory includes 15 cars across three dealerships.

## Run locally

1. Open this folder's `pom.xml` in IntelliJ and choose JDK 17. This API and the dealership console app in the parent folder each have a Maven entry point.
2. In MySQL Workbench, select the existing `CarDealershipDatabase` schema. For a fresh installation, run the SQL below, then execute [schema.sql](database/schema.sql). To load the 15 sample vehicles into **empty tables**, run [demo-data.sql](database/demo-data.sql) once.

   ```sql
   CREATE DATABASE IF NOT EXISTS CarDealershipDatabase;
   USE CarDealershipDatabase;
   ```

3. In the IntelliJ run configuration for `DealershipApiApplication`, set `DEALERSHIP_DB_USER` and `DEALERSHIP_DB_PASSWORD` to your local MySQL credentials. The default connection is `jdbc:mysql://localhost:3306/CarDealershipDatabase`. Set `DEALERSHIP_DB_URL` if your database uses a different address or schema.
4. Run `DealershipApiApplication`. From PowerShell in this folder, you can also use `.\mvnw.cmd spring-boot:run` with the same environment variables and `JAVA_HOME` pointing to JDK 17. Open `http://localhost:8080/api/vehicles` to see the inventory.

## Vehicle endpoints

| Method | Path | Result |
| --- | --- | --- |
| GET | `/api/vehicles` | `200` and a JSON array. With zero matches, the array is empty. |
| GET | `/api/vehicles/{vin}` | `200` and one vehicle, or `404` for an unknown VIN |
| POST | `/api/vehicles` | `201 Created` with the saved vehicle and a `Location` header. A duplicate VIN returns `409`. |
| PUT | `/api/vehicles/{vin}` | `200` with the updated vehicle, or `404` for an unknown VIN |
| DELETE | `/api/vehicles/{vin}` | `204 No Content`. A vehicle referenced by a contract returns `409` and keeps its inventory record. |

Combine any of the following query parameters. All supplied filters must match. Range endpoints are inclusive. Text filters match the complete value and ignore case.

| Search by | Parameters |
| --- | --- |
| Price | `minPrice`, `maxPrice` |
| Make and model | `make`, `model` |
| Model year | `minYear`, `maxYear` |
| Color and vehicle type | `color`, `type` |
| Mileage | `minMiles`, `maxMiles` |

For example, `GET /api/vehicles?make=Tesla&maxMiles=5000` returns the sample Model S Plaid with exactly 5,000 miles.

### Add or update a car

Choose a JSON body in Insomnia. POST requires `vin`, `year`, `make`, and `model`. PUT replaces the record at the VIN in the URL. If you include a VIN in the body, it must match the URL. Send every optional value you want to keep. Omitting `sold` sets it to `false`.

```json
{
  "vin": "DEMOVIN0000000001",
  "year": 2024,
  "make": "Toyota",
  "model": "Camry",
  "vehicleType": "Sedan",
  "color": "Blue",
  "mileage": 8500,
  "price": 24000.00,
  "sold": false
}
```

## Try it in Insomnia

Import the [request collection](docs/Ryuk-Motors.postman_collection.json) using **Import → File**. With the API running, send the requests from top to bottom. The final DELETE removes the demo Toyota so you can repeat the exercise. The collection uses port 8080. The screenshots show the same requests against a separate MySQL test database on API port 18089.

**List the cars.** The GET response contains an array of vehicles.

![Insomnia returning the list of vehicles with HTTP 200](docs/insomnia-all-vehicles.jpg)

**Add a car.** The POST response returns the Toyota's VIN and a 201 Created status.

![Insomnia showing the Toyota request body and the successful 201 Created response](docs/insomnia-create-vehicle.jpg)

## How one search handles ten filters

In [VehicleSearch.java](src/main/java/com/pluralsight/dealership/model/VehicleSearch.java), the price filter starts with this line:

```java
addRange(filters, sql, vehicle.get("price"), minPrice, maxPrice);
```

`addRange` adds a lower bound when the caller supplies a minimum and an upper bound when the caller supplies a maximum. The same helper handles year and mileage. The repository sends the combined conditions to the database, so adding `make=Tesla` to a price search narrows the same query.

## Run the tests

From this folder, run `.\mvnw.cmd clean verify` on Windows or `sh mvnw clean verify` on macOS or Linux. The tests start the API on a random port with an in-memory H2 database and load the workshop schema. They exercise the HTTP requests, service logic and repository together, including duplicate VINs, invalid ranges, and rollback when a contract prevents deletion.
