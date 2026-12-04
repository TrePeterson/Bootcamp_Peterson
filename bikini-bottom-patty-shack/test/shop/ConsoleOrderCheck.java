package shop;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

final class ConsoleOrderCheck {
    static void run() throws IOException {
        Path temp = Files.createTempDirectory("food-shops-console-");
        try {
            Path receipts = temp.resolve("receipts");
            String result = session(receipts,
                    "wrong", "1", "1", "6",          // New Krusty Krab order, try empty checkout
                    "2", "2", "1",                   // Double Krabby Patty as listed
                    "4", "1", "2", "3", "1",         // Medium Kelp Shake and Kelp Fries
                    "6", "2", " ", "124 Conch St", "1",
                    "1", "2", "1", "3", "2",         // Customize a Chumwich Combo
                    "2", "2", "1", "3", "1",         // Extra smoked gouda, add to cart
                    "5", "1", "2", "4", "1", "0",    // Edit, grill the roll, save, return
                    "6", "1", "1", "0");
            require(result.contains("Enter a number from 0 to 1.") && result.contains("Add an item before checkout.")
                    && result.contains("Enter a delivery address."), "Console validates input on the current screen");
            String cardContents = result.lines().filter(line -> line.startsWith("| ") && line.endsWith(" |"))
                    .map(line -> line.substring(2, line.length() - 2).stripTrailing()).collect(Collectors.joining("\n"));
            try (var files = Files.walk(receipts)) {
                List<Path> saved = files.filter(Files::isRegularFile).toList();
                require(saved.size() == 2, "One receipt per confirmed console order");
                for (Path path : saved) {
                    String receipt = Files.readString(path);
                    require(cardContents.contains(receipt), "The saved receipt matches the review");
                    if (receipt.startsWith("Krusty Krab")) {
                        require(receipt.contains("Delivery to 124 Conch St") && receipt.endsWith("Total: $10.05"),
                                "Console demo order uses shared menu prices");
                    } else {
                        require(receipt.contains("Pickup") && receipt.contains("Chumwich Combo")
                                && receipt.contains("Smoked Gouda (extra)") && receipt.contains("Grill the roll")
                                && receipt.endsWith("Total: $9.05"), "Combo edits reach the receipt");
                    }
                }
            }
            Path unpaid = temp.resolve("unpaid");
            session(unpaid, "1", "2", "3", "3", "0", "1", "0"); // Discard a Chum Tots order
            session(unpaid, "1", "1", "3", "1", "6", "1");      // EOF at confirmation
            require(!Files.exists(unpaid), "Unconfirmed console orders produce no receipt");

            String[] themeSwitches = {"1", "1", "0", "1", "2", "0", "0"};
            String themed = session(unpaid, true, themeSwitches);
            require(themed.contains("\u001B[91m|\u001B[0m \u001B[1;93mKrusty Krab\u001B[0m")
                    && themed.contains("\u001B[95m|\u001B[0m \u001B[1;92mChum Bucket\u001B[0m")
                    && themed.lastIndexOf("\u001B[94m+") > themed.indexOf("\u001B[1;92mChum Bucket"),
                    "Restaurant palettes apply to the active order and reset at the main menu");
            require(themed.replaceAll("\u001B\\[[0-9;]*m", "").equals(session(unpaid, themeSwitches)),
                    "The plain console keeps the same borders and layout");
        } finally {
            try (var files = Files.walk(temp)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
            }
        }
        System.out.println("Passed console ordering, cart editing, delivery, and receipt checks.");
    }

    private static String session(Path receipts, String... lines) throws IOException {
        return session(receipts, false, lines);
    }

    private static String session(Path receipts, boolean useColor, String... lines) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            new ConsoleApp(new StringReader(String.join("\n", lines) + "\n"), out,
                    new ReceiptWriter(receipts), useColor).run();
        }
        return bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
