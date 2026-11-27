package com.cnro.storage;

import com.cnro.model.RouteRecord;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles persistent storage of route calculation history and application settings.
 * Operates safely using local files without external database servers.
 */
public class LocalStorage {

    private static final String DIR_NAME = ".cnro";
    private static final String HISTORY_FILE = "route_history.csv";
    private static final String SETTINGS_FILE = "settings.properties";

    private final Path storageDirectory;

    public LocalStorage() {
        this(resolveStorageDir());
    }

    public LocalStorage(Path storageDirectory) {
        this.storageDirectory = storageDirectory;
        initStorage();
    }

    private static Path resolveStorageDir() {
        String userHome = System.getProperty("user.home", ".");
        return Paths.get(userHome, DIR_NAME);
    }

    private void initStorage() {
        try {
            if (!Files.exists(storageDirectory)) {
                Files.createDirectories(storageDirectory);
            }
        } catch (IOException ignored) {
        }
    }

    public Path getStorageDirectory() {
        return storageDirectory;
    }

    /**
     * Appends a route calculation record to persistent storage.
     */
    public synchronized void appendRoute(RouteRecord record) {
        if (record == null) return;
        Path path = storageDirectory.resolve(HISTORY_FILE);
        boolean fileExists = Files.exists(path);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(path.toFile(), StandardCharsets.UTF_8, true))) {
            if (!fileExists || Files.size(path) == 0) {
                writer.write("id,timestamp,source,destination,pathText,totalCost,hopCount,algorithm,networkContext");
                writer.newLine();
            }

            String line = String.format("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",%.2f,%d,\"%s\",\"%s\"",
                    escapeCsv(record.getId()),
                    escapeCsv(record.getTimestamp()),
                    escapeCsv(record.getSource()),
                    escapeCsv(record.getDestination()),
                    escapeCsv(record.getPathText()),
                    record.getTotalCost(),
                    record.getHopCount(),
                    escapeCsv(record.getAlgorithm()),
                    escapeCsv(record.getNetworkContext())
            );
            writer.write(line);
            writer.newLine();
        } catch (IOException e) {
            System.err.println("Failed to persist route record: " + e.getMessage());
        }
    }

    /**
     * Loads all persistent route calculation records.
     */
    public synchronized List<RouteRecord> loadAllRoutes() {
        List<RouteRecord> records = new ArrayList<>();
        Path path = storageDirectory.resolve(HISTORY_FILE);
        if (!Files.exists(path)) {
            return records;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(path.toFile(), StandardCharsets.UTF_8))) {
            String header = reader.readLine(); // skip CSV header
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                RouteRecord record = parseCsvLine(line);
                if (record != null) {
                    records.add(record);
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to read route records: " + e.getMessage());
        }
        return records;
    }

    /**
     * Clears all stored route calculation history.
     */
    public synchronized void clearHistory() {
        Path path = storageDirectory.resolve(HISTORY_FILE);
        try {
            if (Files.exists(path)) {
                Files.delete(path);
            }
        } catch (IOException e) {
            System.err.println("Failed to clear route history file: " + e.getMessage());
        }
    }

    private String escapeCsv(String input) {
        if (input == null) return "";
        return input.replace("\"", "\"\"");
    }

    private RouteRecord parseCsvLine(String line) {
        try {
            List<String> tokens = new ArrayList<>();
            boolean inQuotes = false;
            StringBuilder sb = new StringBuilder();

            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (c == '"') {
                    if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        sb.append('"');
                        i++; // skip escaped quote
                    } else {
                        inQuotes = !inQuotes;
                    }
                } else if (c == ',' && !inQuotes) {
                    tokens.add(sb.toString().trim());
                    sb.setLength(0);
                } else {
                    sb.append(c);
                }
            }
            tokens.add(sb.toString().trim());

            if (tokens.size() >= 9) {
                String id = tokens.get(0);
                String timestamp = tokens.get(1);
                String source = tokens.get(2);
                String destination = tokens.get(3);
                String pathText = tokens.get(4);
                double totalCost = Double.parseDouble(tokens.get(5));
                int hopCount = Integer.parseInt(tokens.get(6));
                String algorithm = tokens.get(7);
                String context = tokens.get(8);

                return new RouteRecord(id, timestamp, source, destination, pathText, totalCost, hopCount, algorithm, context);
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
