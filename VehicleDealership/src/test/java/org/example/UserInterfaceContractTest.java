package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises the sale/lease menus against temporary inventory and contract files. */
class UserInterfaceContractTest {
    private static final String EARLIER_CONTRACT =
            "SALE|20261101|Previous Customer|previous@example.com|90000|2018|Honda|Civic|car|Gray|80000|8000.00"
                    + "|400.00|100.00|295.00|8795.00|NO|0.00\n";

    @TempDir
    Path directory;

    private Path inventory;
    private Path contracts;

    @BeforeEach
    void createFiles() throws IOException {
        inventory = directory.resolve("inventory.csv");
        contracts = directory.resolve("contracts.csv");
        Files.writeString(inventory, """
                Test Motors|100 Test Road|555-0100
                10112|1993|Ford|Explorer|SUV|Red|525123|995.00
                10113|2023|Chevrolet|Silverado|truck|Black|2750|31995.00
                10114|2022|Honda|CR-V|SUV|Blue|40000|15000.00
                10115|2026|Mazda|Miata|car|White|1000|10000.00
                """, StandardCharsets.UTF_8);
        Files.writeString(contracts, EARLIER_CONTRACT, StandardCharsets.UTF_8);
    }

    @Test
    void cashSaleAppendsExactContractAndRemovesVehicleFromDiskAndScreen() throws IOException {
        String output = runConsole(lines("10", "10112", "S", "2026-11-20",
                "Dana Wyatt", "dana@texas.com", "N", "Y", "", "7", "", "99"));

        List<String> saved = Files.readAllLines(contracts, StandardCharsets.UTF_8);
        assertEquals(2, saved.size());
        assertEquals(EARLIER_CONTRACT.stripTrailing(), saved.get(0));
        assertEquals("SALE|20261120|Dana Wyatt|dana@texas.com|10112|1993|Ford|Explorer|SUV|Red|525123|995.00"
                + "|49.75|100.00|295.00|1439.75|NO|0.00", saved.get(1));
        assertNull(reloadInventory().findVehicleByVin(10112));
        assertEquals(3, reloadInventory().getAllVehicles().size());
        assertFalse(lastInventoryListing(output).contains("Explorer"));
        assertTrue(lastInventoryListing(output).contains("Silverado"));
    }

    @Test
    void financedSaleAtPriceCutoffPersistsFortyEightMonthPayment() throws IOException {
        runConsole(lines("10", "10115", "s", "20261120", "Light Yagami",
                "light@example.com", "y", "y", "", "99"));

        String[] fields = lastContractFields();
        assertEquals("SALE", fields[0]);
        assertEquals("10115", fields[4]);
        assertEquals("500.00", fields[12]);
        assertEquals("495.00", fields[14]);
        assertEquals("11095.00", fields[15]);
        assertEquals("YES", fields[16]);
        assertEquals("251.76", fields[17]);
        assertNull(reloadInventory().findVehicleByVin(10115));
    }

    @Test
    void leaseExactlyThreeYearsOldUsesWorkshopTotalsAndRemovesVehicle() throws IOException {
        runConsole(lines("10", "10113", "L", "20261120", "Zachary Westly",
                "zach@texas.com", "Y", "", "99"));

        assertEquals("LEASE|20261120|Zachary Westly|zach@texas.com|10113|2023|Chevrolet|Silverado|truck|Black"
                        + "|2750|31995.00|15997.50|2239.65|18237.15|538.43",
                Files.readAllLines(contracts, StandardCharsets.UTF_8).get(1));
        assertNull(reloadInventory().findVehicleByVin(10113));
    }

    @Test
    void leaseOlderThanThreeYearsIsRejectedBeforeCustomerDetails() throws IOException {
        byte[] beforeInventory = Files.readAllBytes(inventory);
        byte[] beforeContracts = Files.readAllBytes(contracts);

        String output = runConsole(lines("10", "10114", "L", "20261120", "", "7", "", "99"));

        assertArrayEquals(beforeInventory, Files.readAllBytes(inventory));
        assertArrayEquals(beforeContracts, Files.readAllBytes(contracts));
        assertTrue(output.contains("[!]"));
        assertTrue(lastInventoryListing(output).contains("CR-V"));
    }

    @Test
    void unknownVinReturnsToMenuWithoutTouchingEitherFile() throws IOException {
        byte[] beforeInventory = Files.readAllBytes(inventory);
        byte[] beforeContracts = Files.readAllBytes(contracts);

        String output = runConsole(lines("10", "99999", "", "7", "", "99"));

        assertArrayEquals(beforeInventory, Files.readAllBytes(inventory));
        assertArrayEquals(beforeContracts, Files.readAllBytes(contracts));
        assertTrue(lastInventoryListing(output).contains("Explorer"));
    }

    @Test
    void invalidTypeDateNameEmailAndFinanceAnswerCanBeCorrected() throws IOException {
        String output = runConsole(lines("10", "10112", "rent", "S",
                "2026-02-30", "20261120", "", "Dana|Wyatt", "Dana Wyatt",
                "not-an-email", "dana@texas.com", "maybe", "N", "Y", "", "99"));

        String[] fields = lastContractFields();
        assertEquals("20261120", fields[1]);
        assertEquals("Dana Wyatt", fields[2]);
        assertEquals("dana@texas.com", fields[3]);
        assertEquals("NO", fields[16]);
        assertNull(reloadInventory().findVehicleByVin(10112));
        assertTrue(output.contains("[!]"));
    }

    static Stream<String> abandonedForms() {
        return Stream.of(
                lines("10", "X", "", "99"),
                lines("10", "10112", "S", "X", "", "99"),
                lines("10", "10112", "S", "20261120", "Dana Wyatt", "X", "", "99"),
                lines("10", "10112", "S", "20261120", "Dana Wyatt", "dana@texas.com",
                        "N", "N", "", "99"),
                lines("10", "10112", "S", "20261120", "Dana Wyatt"));
    }

    @ParameterizedTest
    @MethodSource("abandonedForms")
    void cancellationDeclineAndEndOfInputDoNotSavePartialContracts(String input) throws IOException {
        byte[] beforeInventory = Files.readAllBytes(inventory);
        byte[] beforeContracts = Files.readAllBytes(contracts);

        assertDoesNotThrow(() -> runConsole(input));

        assertArrayEquals(beforeInventory, Files.readAllBytes(inventory));
        assertArrayEquals(beforeContracts, Files.readAllBytes(contracts));
    }

    @Test
    void emptyInventoryReturnsToMenuWithoutStartingAContract() throws IOException {
        Files.writeString(inventory, "Test Motors|100 Test Road|555-0100\n", StandardCharsets.UTF_8);
        byte[] beforeContracts = Files.readAllBytes(contracts);

        runConsole(lines("10", "", "99"));

        assertTrue(reloadInventory().getAllVehicles().isEmpty());
        assertArrayEquals(beforeContracts, Files.readAllBytes(contracts));
    }

    @Test
    void blankDateUsesTodayAndFirstContractCreatesTheFile() throws IOException {
        Files.delete(contracts);
        String before = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);

        runConsole(lines("10", "10112", "S", "", "Dana Wyatt", "dana@texas.com", "N", "Y", "", "99"));

        String after = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        List<String> saved = Files.readAllLines(contracts, StandardCharsets.UTF_8);
        assertEquals(1, saved.size());
        String savedDate = saved.get(0).split("\\|", -1)[1];
        assertTrue(savedDate.equals(before) || savedDate.equals(after));
        assertNull(reloadInventory().findVehicleByVin(10112));
    }

    @Test
    void sequentialSaleAndLeaseAppendAndCannotResellTheRemovedVehicle() throws IOException {
        runConsole(lines("10", "10112", "S", "20261120", "Dana Wyatt", "dana@texas.com",
                "N", "Y", "",
                "10", "10112", "",
                "10", "10113", "L", "20261120", "Zachary Westly", "zach@texas.com",
                "Y", "", "99"));

        List<String> saved = Files.readAllLines(contracts, StandardCharsets.UTF_8);
        assertEquals(3, saved.size(), "An attempted repeat sale must not append a duplicate contract.");
        assertEquals(EARLIER_CONTRACT.stripTrailing(), saved.get(0));
        assertTrue(saved.get(1).startsWith("SALE|20261120|Dana Wyatt|"));
        assertTrue(saved.get(2).startsWith("LEASE|20261120|Zachary Westly|"));
        Dealership reloaded = reloadInventory();
        assertEquals(2, reloaded.getAllVehicles().size());
        assertNull(reloaded.findVehicleByVin(10112));
        assertNull(reloaded.findVehicleByVin(10113));
    }

    @Test
    void contractWriteFailureKeepsInventoryAndAllowsAnotherMenuAction() throws IOException {
        byte[] beforeInventory = Files.readAllBytes(inventory);
        byte[] beforeContracts = Files.readAllBytes(contracts);
        ContractDataManager failingManager = new ContractDataManager(contracts) {
            @Override
            public void saveContract(Contract contract, Dealership remainingInventory,
                                     DealershipFileManager inventoryManager) throws IOException {
                throw new IOException("Simulated contract file failure");
            }
        };

        String output = runConsole(cashSaleThenList(), new DealershipFileManager(inventory), failingManager);

        assertArrayEquals(beforeInventory, Files.readAllBytes(inventory));
        assertArrayEquals(beforeContracts, Files.readAllBytes(contracts));
        assertTrue(lastInventoryListing(output).contains("Explorer"));
        assertTrue(output.contains("[!]"));
    }

    @Test
    void inventoryWriteFailureRollsBackContractAndPreservesLoadedInventory() throws IOException {
        byte[] beforeInventory = Files.readAllBytes(inventory);
        byte[] beforeContracts = Files.readAllBytes(contracts);
        Dealership loaded = reloadInventory();
        DealershipFileManager failingManager = new DealershipFileManager(inventory) {
            @Override
            public Dealership getDealership() {
                return loaded;
            }

            @Override
            public void saveDealership(Dealership dealership) throws IOException {
                throw new IOException("Simulated inventory file failure");
            }
        };

        String output = runConsole(cashSaleThenList(), failingManager, new ContractDataManager(contracts));

        assertArrayEquals(beforeInventory, Files.readAllBytes(inventory));
        assertArrayEquals(beforeContracts, Files.readAllBytes(contracts));
        assertNotNull(loaded.findVehicleByVin(10112));
        assertTrue(lastInventoryListing(output).contains("Explorer"));
        assertTrue(output.contains("[!]"));
    }

    @Test
    void rollbackFailureStopsSessionBeforeAnotherActionCanRun() {
        ContractDataManager failingManager = new ContractDataManager(contracts) {
            @Override
            public void saveContract(Contract contract, Dealership remainingInventory,
                                     DealershipFileManager inventoryManager) throws IOException {
                IOException failure = new IOException("Simulated inventory save failure");
                failure.addSuppressed(new IOException("Simulated contract rollback failure"));
                throw failure;
            }
        };

        String output = runConsole(cashSaleThenList(), new DealershipFileManager(inventory), failingManager);

        assertTrue(output.contains("[!]"));
        assertFalse(output.contains("THE FULL LINEUP"),
                "An uncertain save result must stop the session instead of accepting more transactions.");
    }

    private Dealership reloadInventory() throws IOException {
        return new DealershipFileManager(inventory).getDealership();
    }

    private String[] lastContractFields() throws IOException {
        List<String> records = Files.readAllLines(contracts, StandardCharsets.UTF_8);
        assertEquals(2, records.size(), "One completed transaction must append one contract.");
        return records.get(1).split("\\|", -1);
    }

    private static String lastInventoryListing(String output) {
        int start = output.lastIndexOf("THE FULL LINEUP");
        assertTrue(start >= 0, "The inventory list should still be available after the transaction.");
        return output.substring(start);
    }

    private String runConsole(String input) {
        return runConsole(input, new DealershipFileManager(inventory), new ContractDataManager(contracts));
    }

    private String runConsole(String input, DealershipFileManager inventoryManager,
                              ContractDataManager contractManager) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (Scanner scanner = new Scanner(input);
             PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            new UserInterface(scanner, output, inventoryManager, contractManager, false).display();
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private static String cashSaleThenList() {
        return lines("10", "10112", "S", "20261120", "Dana Wyatt", "dana@texas.com",
                "N", "Y", "", "7", "", "99");
    }

    private static String lines(String... values) {
        return String.join("\n", values) + "\n";
    }
}
