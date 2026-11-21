package org.example;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** Appends completed sales and leases to the dealership's contract history. */
public class ContractDataManager {
    private final Path filePath;

    public ContractDataManager() {
        this(defaultPath());
    }

    public ContractDataManager(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath, "Contracts path is required.")
                .toAbsolutePath().normalize();
    }

    private static Path defaultPath() {
        String configured = System.getProperty("dealership.contracts");
        if (configured != null) {
            return Path.of(configured);
        }
        return Path.of(System.getProperty("dealership.inventory", "inventory.csv"))
                .toAbsolutePath().normalize().resolveSibling("contracts.csv");
    }

    public Path getFilePath() {
        return filePath;
    }

    /** Adds one record without replacing any previously saved contracts. */
    public void saveContract(Contract contract) throws IOException {
        appendAndSave(createRecord(contract), () -> { });
    }

    /**
     * Appends the contract, then saves the inventory with this vehicle removed.
     * If the inventory save fails, the newly appended bytes are rolled back.
     */
    public void saveContract(Contract contract, Dealership remainingInventory,
                             DealershipFileManager inventoryManager) throws IOException {
        String record = createRecord(contract);
        if (remainingInventory == null || inventoryManager == null) {
            throw new IOException("An inventory and its file manager are required.");
        }
        Path inventoryPath = inventoryManager.getFilePath();
        if (filePath.equals(inventoryPath)
                || (Files.exists(filePath) && Files.exists(inventoryPath)
                && Files.isSameFile(filePath, inventoryPath))) {
            throw new IOException("Contracts and inventory must use different files.");
        }
        if (remainingInventory.findVehicleByVin(contract.getVehicleSold().getVin()) != null) {
            throw new IOException("Remove the contracted vehicle from the candidate inventory before saving.");
        }
        appendAndSave(record, () -> inventoryManager.saveDealership(remainingInventory));
    }

    private void appendAndSave(String record, InventorySave inventorySave) throws IOException {
        if (!Files.isDirectory(filePath.getParent())) {
            throw new IOException("Contracts folder does not exist: " + filePath.getParent());
        }
        boolean existedBefore = Files.exists(filePath);
        boolean rolledBackToEmpty = false;
        boolean completed = false;
        // This desktop app expects one active session per inventory file. The lock also
        // prevents a cooperating writer from appending during this save/rollback.
        try (FileChannel channel = FileChannel.open(filePath, StandardOpenOption.CREATE,
                StandardOpenOption.READ, StandardOpenOption.WRITE);
             FileLock ignored = channel.lock()) {
            long originalSize = channel.size();
            try {
                String separator = needsLineBreak(channel, originalSize) ? "\n" : "";
                ByteBuffer bytes = StandardCharsets.UTF_8.encode(separator + record + "\n");
                channel.position(originalSize);
                while (bytes.hasRemaining()) {
                    channel.write(bytes);
                }
                channel.force(true);
                inventorySave.save();
                completed = true;
            } catch (IOException | RuntimeException exception) {
                IOException failure = asIOException(exception);
                try {
                    channel.truncate(originalSize);
                    channel.force(true);
                    rolledBackToEmpty = originalSize == 0;
                } catch (IOException | RuntimeException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        } catch (IOException | RuntimeException exception) {
            IOException failure = asIOException(exception);
            if (completed) {
                // A close/lock-release failure happened after both writes succeeded.
                // Signal uncertainty so the UI does not encourage a duplicate retry.
                failure.addSuppressed(new IOException(
                        "Data was saved before closing the file failed. Check both files before retrying."));
            } else if (!existedBefore && rolledBackToEmpty && failure.getSuppressed().length == 0) {
                try {
                    Files.deleteIfExists(filePath);
                } catch (IOException cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
            }
            throw failure;
        }
    }

    private static boolean needsLineBreak(FileChannel channel, long size) throws IOException {
        if (size == 0) {
            return false;
        }
        ByteBuffer lastByte = ByteBuffer.allocate(1);
        if (channel.read(lastByte, size - 1) != 1) {
            throw new IOException("Unable to check the last contract record.");
        }
        byte character = lastByte.array()[0];
        return character != '\n' && character != '\r';
    }

    private static IOException asIOException(Exception exception) {
        return exception instanceof IOException io ? io
                : new IOException("Contract was not saved: " + exception.getMessage(), exception);
    }

    private String createRecord(Contract contract) throws IOException {
        try {
            Objects.requireNonNull(contract, "Contract is required.");
            String type;
            if (contract instanceof SalesContract) {
                type = "SALE";
            } else if (contract instanceof LeaseContract) {
                type = "LEASE";
            } else {
                throw new IllegalArgumentException("Unsupported contract type.");
            }
            String date = Vehicle.requireText(contract.getDate(), "Contract date");
            if (!date.matches("[0-9]{8}")) {
                throw new IllegalArgumentException("Contract date must use yyyyMMdd.");
            }
            if (LocalDate.parse(date, DateTimeFormatter.BASIC_ISO_DATE).getYear() < 1) {
                throw new IllegalArgumentException("Contract year must be between 0001 and 9999.");
            }
            String name = Vehicle.requireText(contract.getCustomerName(), "Customer name");
            String email = Vehicle.requireText(contract.getCustomerEmail(), "Customer email");
            if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
                throw new IllegalArgumentException("Enter an email such as name@example.com.");
            }
            Vehicle vehicle = Objects.requireNonNull(contract.getVehicleSold(), "Vehicle is required.");
            Vehicle checked = new Vehicle(vehicle.getVin(), vehicle.getYear(), vehicle.getMake(),
                    vehicle.getModel(), vehicle.getVehicleType(), vehicle.getColor(),
                    vehicle.getOdometer(), vehicle.getPrice());
            StringBuilder record = new StringBuilder(type).append('|').append(date)
                    .append('|').append(name).append('|').append(email)
                    .append('|').append(checked.getVin()).append('|').append(checked.getYear())
                    .append('|').append(checked.getMake()).append('|').append(checked.getModel())
                    .append('|').append(checked.getVehicleType()).append('|').append(checked.getColor())
                    .append('|').append(checked.getOdometer()).append('|').append(money(checked.getPrice()));
            if (contract instanceof SalesContract sale) {
                record.append('|').append(money(sale.getSalesTaxAmount()))
                        .append('|').append(money(sale.getRecordingFee()))
                        .append('|').append(money(sale.getProcessingFee()))
                        .append('|').append(money(sale.getTotalPrice()))
                        .append('|').append(sale.isFinance() ? "YES" : "NO")
                        .append('|').append(money(sale.getMonthlyPayment()));
            } else if (contract instanceof LeaseContract lease) {
                record.append('|').append(money(lease.getExpectedEndingValue()))
                        .append('|').append(money(lease.getLeaseFee()))
                        .append('|').append(money(lease.getTotalPrice()))
                        .append('|').append(money(lease.getMonthlyPayment()));
            }
            return record.toString();
        } catch (RuntimeException exception) {
            throw new IOException("Contract was not saved: " + exception.getMessage(), exception);
        }
    }

    private static String money(BigDecimal value) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException("Contract amounts must be nonnegative.");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }

    @FunctionalInterface
    private interface InventorySave {
        void save() throws IOException;
    }
}
