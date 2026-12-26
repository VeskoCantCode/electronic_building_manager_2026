package org.informatics.util;

import org.informatics.dto.PaidFeeExportDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaidFeeCsvWriterTest {

    @Test
    void appendPaymentCreatesHeaderEscapesFieldsAndAppendsRows(@TempDir Path tempDir) throws IOException {
        Path csvFile = tempDir.resolve("exports").resolve("paid_fees.csv");
        PaidFeeCsvWriter writer = new PaidFeeCsvWriter(csvFile);

        writer.appendPayment(new PaidFeeExportDto(
                "HomeCare, \"BG\" Ltd",
                "Ivan Petrov",
                "10 Vitosha Blvd, Entrance A",
                "12A",
                new BigDecimal("145.50"),
                LocalDate.of(2026, 12, 10)));

        writer.appendPayment(new PaidFeeExportDto(
                "Alpha Manage",
                "Elena Dimitrova",
                "5 Rakovski St",
                "4",
                new BigDecimal("90.00"),
                LocalDate.of(2026, 12, 15)));

        List<String> lines = Files.readAllLines(csvFile);
        assertEquals(3, lines.size());
        assertEquals("Company,Employee,Building,Apartment,Amount Paid,Payment Date", lines.get(0));
        assertEquals(
                "\"HomeCare, \"\"BG\"\" Ltd\",Ivan Petrov,\"10 Vitosha Blvd, Entrance A\",12A,145.50,2026-12-10",
                lines.get(1));
        assertEquals("Alpha Manage,Elena Dimitrova,5 Rakovski St,4,90.00,2026-12-15", lines.get(2));
    }

    @Test
    void appendPaymentRejectsNullOrIncompleteExportDto(@TempDir Path tempDir) {
        PaidFeeCsvWriter writer = new PaidFeeCsvWriter(tempDir.resolve("paid_fees.csv"));

        assertThrows(IllegalArgumentException.class, () -> writer.appendPayment(null));
        assertThrows(IllegalArgumentException.class, () -> writer.appendPayment(
                new PaidFeeExportDto("HomeCare", null, "Address", "1", new BigDecimal("50.00"), LocalDate.now())));
    }

    @Test
    void appendPaymentThrowsIOExceptionWhenTargetIsDirectory(@TempDir Path tempDir) {
        PaidFeeCsvWriter writer = new PaidFeeCsvWriter(tempDir);

        assertThrows(IOException.class, () -> writer.appendPayment(new PaidFeeExportDto(
                "HomeCare",
                "Ivan Petrov",
                "10 Vitosha Blvd",
                "1",
                new BigDecimal("50.00"),
                LocalDate.of(2026, 12, 1))));
    }
}
