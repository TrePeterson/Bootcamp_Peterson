package com.pluralsight.dealership;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.jdbc.Sql;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource("classpath:vehicle-test.properties")
@Sql("/vehicle-fixtures.sql")
class VehiclesApiTest {
    private static final String CAMRY = "4T1BE46K99U000001";
    private static final String CIVIC = "2HGFC2F55JH000002";
    private static final String RAV4 = "4T3R1RFV7PU000003";
    private static final String NEW_VIN = "1HGCM82633A004352";
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate database;

    @Test
    void listsAllVehiclesAndMatchesCombinedFilters() throws Exception {
        assertThat(findVins("")).containsExactlyInAnyOrder(CAMRY, CIVIC, RAV4);
        assertThat(findVins("?make=Toyota&color=Blue")).containsExactly(RAV4);
        assertThat(findVins("?make=Toyota&model=Civic")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "minPrice=30000, 4T3R1RFV7PU000003",
            "maxPrice=18000, 4T1BE46K99U000001",
            "minYear=2023, 4T3R1RFV7PU000003",
            "maxYear=2020, 4T1BE46K99U000001",
            "minMiles=20000, 4T1BE46K99U000001",
            "maxMiles=5000, 4T3R1RFV7PU000003",
            "make=honda, 2HGFC2F55JH000002",
            "model=camry, 4T1BE46K99U000001",
            "color=red, 4T1BE46K99U000001",
            "type=suv, 4T3R1RFV7PU000003"
    })
    void filtersByEachWorkbookParameter(String query, String expectedVin) throws Exception {
        assertThat(findVins("?" + query)).containsExactly(expectedVin);
    }

    @ParameterizedTest
    @ValueSource(strings = {"minPrice=600&maxPrice=500", "minYear=2024&maxYear=2020",
            "minMiles=100&maxMiles=10", "minPrice=abc"})
    void rejectsInvalidSearchRanges(String query) throws Exception {
        request("GET", "?" + query, null, 400);
    }

    @Test
    void createsReadsUpdatesAndDeletesAVehicle() throws Exception {
        HttpResponse<String> created = request("POST", "", vehicle(NEW_VIN, "Silver"), 201);
        assertThat(created.headers().firstValue("Location").orElseThrow())
                .endsWith("/api/vehicles/" + NEW_VIN);
        assertThat(readColor(NEW_VIN)).isEqualTo("Silver");

        request("PUT", "/" + NEW_VIN, vehicle(NEW_VIN, "Gold"), 200);
        assertThat(readColor(NEW_VIN)).isEqualTo("Gold");

        request("DELETE", "/" + NEW_VIN, null, 204);
        request("GET", "/" + NEW_VIN, null, 404);
        request("PUT", "/" + NEW_VIN, vehicle(NEW_VIN, "White"), 404);
        request("DELETE", "/" + NEW_VIN, null, 404);
    }

    @Test
    void duplicateVinAndMismatchedVinCannotReplaceAnExistingVehicle() throws Exception {
        request("POST", "", vehicle(CAMRY, "Green"), 409);
        request("PUT", "/" + CAMRY, vehicle(CIVIC, "Green"), 400);
        assertThat(readColor(CAMRY)).isEqualTo("Red");
        assertThat(readColor(CIVIC)).isEqualTo("Blue");
    }

    @Test
    void rejectsNegativePriceAndBlankMake() throws Exception {
        String valid = vehicle(NEW_VIN, "White");
        request("POST", "", valid.replace("15000.00", "-1.00"), 400);
        request("POST", "", valid.replace("Honda", " "), 400);
        request("GET", "/" + NEW_VIN, null, 404);
    }

    @Test
    void deletesInventoryListingAlongWithVehicle() throws Exception {
        database.update("INSERT INTO inventory (dealership_id, vin) VALUES (1, ?)", CAMRY);
        request("DELETE", "/" + CAMRY, null, 204);
        assertThat(countInventoryRows(CAMRY)).isZero();
        request("GET", "/" + CAMRY, null, 404);
    }

    @Test
    void protectedVehicleKeepsItsInventoryListingAndContract() throws Exception {
        database.update("INSERT INTO inventory (dealership_id, vin) VALUES (1, ?)", CAMRY);
        database.update("""
                INSERT INTO sales_contracts (vin, dealership_id, customer_name, sale_date, sale_price)
                VALUES (?, 1, 'Sample Buyer', '2025-03-17', 18000)
                """, CAMRY);
        request("DELETE", "/" + CAMRY, null, 409);
        assertThat(countInventoryRows(CAMRY)).isOne();
        assertThat(database.queryForObject("SELECT COUNT(*) FROM sales_contracts WHERE vin = ?",
                Integer.class, CAMRY)).isOne();
        assertThat(readColor(CAMRY)).isEqualTo("Red");
    }

    private int countInventoryRows(String vin) {
        return database.queryForObject("SELECT COUNT(*) FROM inventory WHERE vin = ?", Integer.class, vin);
    }

    private List<String> findVins(String query) throws Exception {
        return JsonPath.read(request("GET", query, null, 200).body(), "$[*].vin");
    }

    private String readColor(String vin) throws Exception {
        return JsonPath.read(request("GET", "/" + vin, null, 200).body(), "$.color");
    }

    private String vehicle(String vin, String color) {
        return """
                {"vin":"%s","year":2020,"make":"Honda","model":"Accord","vehicleType":"Sedan",
                 "color":"%s","mileage":8400,"price":15000.00,"sold":false}
                """.formatted(vin, color);
    }

    private HttpResponse<String> request(String method, String path, String body, int expectedStatus)
            throws Exception {
        URI uri = URI.create("http://localhost:" + port + "/api/vehicles" + path);
        HttpRequest.Builder request = HttpRequest.newBuilder(uri);
        HttpRequest.BodyPublisher publisher = HttpRequest.BodyPublishers.noBody();
        if (body != null) {
            request.header("Content-Type", "application/json");
            publisher = HttpRequest.BodyPublishers.ofString(body);
        }
        HttpResponse<String> response = CLIENT.send(request.method(method, publisher).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("%s %s returned %s", method, path, response.body())
                .isEqualTo(expectedStatus);
        return response;
    }
}
