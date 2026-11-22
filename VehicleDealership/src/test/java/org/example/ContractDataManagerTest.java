package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ContractDataManagerTest {
    @TempDir
    Path directory;

    @Test
    void appendsSaleAndLeaseWithoutChangingEarlierRecords() throws IOException {
        Path contracts = directory.resolve("contracts.csv");
        String earlier = "An earlier record kept exactly as written\r\n";
        Files.writeString(contracts, earlier, StandardCharsets.UTF_8);
        ContractDataManager manager = new ContractDataManager(contracts);

        manager.saveContract(sale());
        manager.saveContract(lease());

        String saved = Files.readString(contracts, StandardCharsets.UTF_8);
        assertTrue(saved.startsWith(earlier));
        List<String> records = Files.readAllLines(contracts, StandardCharsets.UTF_8);
        assertEquals(3, records.size());
        assertEquals("SALE|20210928|Dana Wyatt|dana@texas.com|10112|1993|Ford|Explorer|SUV|Red|525123|995.00|49.75|100.00|295.00|1439.75|NO|0.00",
                records.get(1));
        assertEquals("LEASE|20210928|Zachary Westly|zach@texas.com|37846|2021|Chevrolet|Silverado|truck|Black|2750|31995.00|15997.50|2239.65|18237.15|538.43",
                records.get(2));
    }

    @Test
    void insertsALineBreakWhenAnExistingFileHasNone() throws IOException {
        Path contracts = directory.resolve("contracts.csv");
        Files.writeString(contracts, "earlier record");

        new ContractDataManager(contracts).saveContract(sale());

        String saved = Files.readString(contracts);
        assertTrue(saved.startsWith("earlier record\nSALE|"));
        assertEquals(2, Files.readAllLines(contracts).size());
    }

    @Test
    void createsANewLedgerWithOneUtf8Record() throws IOException {
        Path contracts = directory.resolve("contracts.csv");
        SalesContract contract = sale();
        contract.setCustomerName("Zoë García");

        new ContractDataManager(contracts).saveContract(contract);

        List<String> lines = Files.readAllLines(contracts, StandardCharsets.UTF_8);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains("|Zoë García|"));
        assertEquals(18, lines.get(0).split("\\|", -1).length);
    }

    @Test
    void financedSaleUsesYesAndComputedMonthlyPayment() throws IOException {
        Path contracts = directory.resolve("contracts.csv");
        SalesContract contract = sale();
        contract.setFinance(true);

        new ContractDataManager(contracts).saveContract(contract);

        String[] fields = Files.readString(contracts).trim().split("\\|", -1);
        assertEquals("YES", fields[16]);
        assertEquals(contract.getMonthlyPayment().toPlainString(), fields[17]);
        assertTrue(new BigDecimal(fields[17]).signum() > 0);
    }

    @Test
    void rejectsNullAndUnsupportedContractsBeforeCreatingAFile() {
        Path contracts = directory.resolve("contracts.csv");
        ContractDataManager manager = new ContractDataManager(contracts);
        Contract unsupported = new Contract("20210928", "Dana Wyatt", "dana@texas.com", saleVehicle()) {
            @Override
            public BigDecimal getTotalPrice() {
                return BigDecimal.ZERO;
            }

            @Override
            public BigDecimal getMonthlyPayment() {
                return BigDecimal.ZERO;
            }
        };

        assertThrows(IOException.class, () -> manager.saveContract(null));
        assertThrows(IOException.class, () -> manager.saveContract(unsupported));
        assertFalse(Files.exists(contracts));
    }

    @Test
    void rejectsInvalidGetterValuesWithoutTouchingAnExistingLedger() throws IOException {
        Path contracts = directory.resolve("contracts.csv");
        byte[] earlier = "earlier record\n".getBytes(StandardCharsets.UTF_8);
        Files.write(contracts, earlier);
        SalesContract invalid = new SalesContract("20210928", "Dana Wyatt", "dana@texas.com", saleVehicle(), false) {
            @Override
            public String getCustomerName() {
                return "Dana|Injected\nrecord";
            }
        };

        assertThrows(IOException.class, () -> new ContractDataManager(contracts).saveContract(invalid));
        assertArrayEquals(earlier, Files.readAllBytes(contracts));
    }

    @Test
    void failedContractOpenDoesNotSaveTheCandidateInventory() throws IOException {
        Path contractsDirectory = directory.resolve("contracts.csv");
        Files.createDirectory(contractsDirectory);
        Path inventory = createInventory();
        byte[] before = Files.readAllBytes(inventory);
        boolean[] attemptedInventorySave = {false};
        DealershipFileManager inventoryManager = new DealershipFileManager(inventory) {
            @Override
            public void saveDealership(Dealership dealership) {
                attemptedInventorySave[0] = true;
            }
        };

        assertThrows(IOException.class, () -> new ContractDataManager(contractsDirectory)
                .saveContract(sale(), emptyInventory(), inventoryManager));

        assertFalse(attemptedInventorySave[0]);
        assertArrayEquals(before, Files.readAllBytes(inventory));
    }

    @Test
    void failedInventorySaveRestoresTheExactPreviousLedgerBytes() throws IOException {
        Path contracts = directory.resolve("contracts.csv");
        byte[] earlier = "earlier record without newline".getBytes(StandardCharsets.UTF_8);
        Files.write(contracts, earlier);
        Path inventory = createInventory();
        byte[] inventoryBefore = Files.readAllBytes(inventory);
        DealershipFileManager failingManager = new DealershipFileManager(inventory) {
            @Override
            public void saveDealership(Dealership dealership) throws IOException {
                assertTrue(Files.readString(contracts).contains("\nSALE|"),
                        "The contract must be appended before the inventory save.");
                throw new IOException("Simulated inventory disk failure");
            }
        };

        IOException failure = assertThrows(IOException.class, () -> new ContractDataManager(contracts)
                .saveContract(sale(), emptyInventory(), failingManager));

        assertEquals(0, failure.getSuppressed().length);
        assertArrayEquals(earlier, Files.readAllBytes(contracts));
        assertArrayEquals(inventoryBefore, Files.readAllBytes(inventory));
    }

    @Test
    void failedInventorySaveRemovesANewEmptyLedgerAfterRollback() throws IOException {
        Path contracts = directory.resolve("contracts.csv");
        Path inventory = createInventory();
        DealershipFileManager failingManager = new DealershipFileManager(inventory) {
            @Override
            public void saveDealership(Dealership dealership) throws IOException {
                throw new IOException("Simulated inventory disk failure");
            }
        };

        assertThrows(IOException.class, () -> new ContractDataManager(contracts)
                .saveContract(sale(), emptyInventory(), failingManager));

        assertFalse(Files.exists(contracts));
        assertNotNull(new DealershipFileManager(inventory).getDealership().findVehicleByVin(10112));
    }

    @Test
    void completeSaveAppendsHistoryAndRemovesVehicleOnReload() throws IOException {
        Path inventory = createInventory();
        Path contracts = directory.resolve("contracts.csv");
        DealershipFileManager inventoryManager = new DealershipFileManager(inventory);
        Dealership remaining = inventoryManager.getDealership();
        remaining.removeVehicle(remaining.findVehicleByVin(10112));

        new ContractDataManager(contracts).saveContract(sale(), remaining, inventoryManager);

        assertEquals(1, Files.readAllLines(contracts).size());
        assertNull(inventoryManager.getDealership().findVehicleByVin(10112));
        assertEquals("Test Motors", inventoryManager.getDealership().getName());
    }

    @Test
    void rejectsSameContractAndInventoryPathWithoutChangingEitherFile() throws IOException {
        Path inventory = createInventory();
        byte[] before = Files.readAllBytes(inventory);

        assertThrows(IOException.class, () -> new ContractDataManager(inventory)
                .saveContract(sale(), emptyInventory(), new DealershipFileManager(inventory)));

        assertArrayEquals(before, Files.readAllBytes(inventory));
    }

    @Test
    void rejectsCandidateInventoryThatStillContainsTheContractedVehicle() throws IOException {
        Path inventory = createInventory();
        Path contracts = directory.resolve("contracts.csv");
        DealershipFileManager inventoryManager = new DealershipFileManager(inventory);

        assertThrows(IOException.class, () -> new ContractDataManager(contracts)
                .saveContract(sale(), inventoryManager.getDealership(), inventoryManager));

        assertFalse(Files.exists(contracts));
        assertNotNull(inventoryManager.getDealership().findVehicleByVin(10112));
    }

    private Path createInventory() throws IOException {
        Path inventory = directory.resolve("inventory.csv");
        Dealership dealership = emptyInventory();
        dealership.addVehicle(saleVehicle());
        new DealershipFileManager(inventory).saveDealership(dealership);
        return inventory;
    }

    private Dealership emptyInventory() {
        return new Dealership("Test Motors", "100 Test Road", "555-0100");
    }

    private SalesContract sale() {
        return new SalesContract("20210928", "Dana Wyatt", "dana@texas.com", saleVehicle(), false);
    }

    private Vehicle saleVehicle() {
        return new Vehicle(10112, 1993, "Ford", "Explorer", "SUV", "Red", 525123,
                new BigDecimal("995.00"));
    }

    private LeaseContract lease() {
        Vehicle vehicle = new Vehicle(37846, 2021, "Chevrolet", "Silverado", "truck", "Black", 2750,
                new BigDecimal("31995.00"));
        return new LeaseContract("20210928", "Zachary Westly", "zach@texas.com", vehicle);
    }
}
