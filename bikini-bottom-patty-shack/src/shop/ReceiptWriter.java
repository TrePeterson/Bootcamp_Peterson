package shop;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public final class ReceiptWriter {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private final Path directory;
    private final Clock clock;

    public ReceiptWriter(Path directory) {
        this(directory, Clock.systemDefaultZone());
    }

    ReceiptWriter(Path directory, Clock clock) {
        this.directory = Objects.requireNonNull(directory);
        this.clock = Objects.requireNonNull(clock);
    }

    public Path save(Order order) throws IOException {
        if (order.needsAddress()) throw new IllegalStateException("Enter a delivery address before confirming.");
        if (order.isEmpty()) {
            throw new IllegalStateException("Add an entrée, drink, or side before checking out.");
        }
        String name = LocalDateTime.now(clock).format(STAMP) + ".txt";
        Files.createDirectories(directory);
        Path staged = Files.createTempFile(directory, ".receipt-", ".tmp");
        try {
            Files.writeString(staged, order.describe(), StandardCharsets.UTF_8);
            for (int sequence = 1; ; sequence++) {
                // Keep the real checkout time in the filename even during a rush.
                Path folder = sequence == 1 ? directory : directory.resolve(String.valueOf(sequence));
                Files.createDirectories(folder);
                Path target = folder.resolve(name);
                if (Files.exists(target)) {
                    continue;
                }
                Path claim = folder.resolve("." + name + ".lock");
                try {
                    Files.createFile(claim);
                } catch (FileAlreadyExistsException concurrentCheckout) {
                    continue;
                }
                try {
                    // All writers claim the name before publishing the completed file.
                    Files.move(staged, target);
                    return target;
                } catch (FileAlreadyExistsException previousReceipt) {
                    // Another writer finished between the existence check and our claim.
                } finally {
                    discardTemporary(claim);
                }
            }
        } finally {
            discardTemporary(staged);
        }
    }

    private static void discardTemporary(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException busy) {
            // A successfully published receipt stays valid even if temporary cleanup is delayed.
            file.toFile().deleteOnExit();
        }
    }
}
