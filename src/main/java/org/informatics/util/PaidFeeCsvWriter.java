package org.informatics.util;

import org.informatics.dto.PaidFeeExportDto;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class PaidFeeCsvWriter {
    private static final String HEADER = "Company,Employee,Building,Apartment,Amount Paid,Payment Date";

    private final Path filePath;

    public PaidFeeCsvWriter(Path filePath) {
        if (filePath == null) {
            throw new IllegalArgumentException("Export file path is required.");
        }
        this.filePath = filePath;
    }

    public Path getFilePath() {
        return filePath;
    }

    public synchronized void appendPayment(PaidFeeExportDto payment) throws IOException {
        if (payment == null) {
            throw new IllegalArgumentException("Payment export data is required.");
        }
        if (payment.getCompanyName() == null
                || payment.getEmployeeName() == null
                || payment.getBuildingAddress() == null
                || payment.getApartmentNumber() == null
                || payment.getAmountPaid() == null
                || payment.getPaymentDate() == null) {
            throw new IllegalArgumentException("Completed payment export data is incomplete.");
        }

        Path parent = filePath.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        boolean writeHeader = Files.notExists(filePath) || Files.size(filePath) == 0;
        try (BufferedWriter writer = Files.newBufferedWriter(
                filePath,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND)) {
            if (writeHeader) {
                writer.write(HEADER);
                writer.newLine();
            }
            writer.write(formatRow(payment));
            writer.newLine();
        }
    }

    private String formatRow(PaidFeeExportDto payment) {
        return escapeCsv(payment.getCompanyName()) + ","
                + escapeCsv(payment.getEmployeeName()) + ","
                + escapeCsv(payment.getBuildingAddress()) + ","
                + escapeCsv(payment.getApartmentNumber()) + ","
                + escapeCsv(payment.getAmountPaid().toPlainString()) + ","
                + escapeCsv(payment.getPaymentDate().toString());
    }

    private String escapeCsv(String value) {
        boolean needsQuotes = value.contains(",")
                || value.contains("\"")
                || value.contains("\n")
                || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
