package org.informatics.ui;

import org.informatics.data.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class ConsoleInput {
    private final Scanner scanner;

    public ConsoleInput(Scanner scanner) {
        this.scanner = scanner;
    }

    public void printHeader(String title) {
        System.out.println();
        System.out.println("========================================");
        System.out.println(" " + title);
        System.out.println("========================================");
    }

    public void printDivider() {
        System.out.println("----------------------------------------");
    }

    public String readLine(String prompt) {
        System.out.print(prompt + ": ");
        System.out.flush();
        if (!scanner.hasNextLine()) {
            throw new IllegalStateException("Input stream closed.");
        }
        return scanner.nextLine().trim();
    }

    public String readRequiredString(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isBlank()) {
                return value;
            }
            System.out.println("Value cannot be empty. Please try again.");
        }
    }

    public int readInt(String prompt) {
        while (true) {
            String raw = readLine(prompt);
            try {
                return Integer.parseInt(raw);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    public long readLong(String prompt) {
        while (true) {
            String raw = readLine(prompt);
            try {
                return Long.parseLong(raw);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid numeric ID.");
            }
        }
    }

    public BigDecimal readBigDecimal(String prompt) {
        while (true) {
            String raw = readLine(prompt + " (e.g. 25.50)");
            try {
                return new BigDecimal(raw);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid decimal number.");
            }
        }
    }

    public LocalDate readLocalDate(String prompt) {
        while (true) {
            String raw = readLine(prompt + " (YYYY-MM-DD)");
            try {
                return LocalDate.parse(raw);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Please use YYYY-MM-DD (e.g. 2026-12-01).");
            }
        }
    }

    public boolean readBoolean(String prompt) {
        while (true) {
            String raw = readLine(prompt + " (y/n)").toLowerCase();
            if ("y".equals(raw) || "yes".equals(raw) || "true".equals(raw)) {
                return true;
            }
            if ("n".equals(raw) || "no".equals(raw) || "false".equals(raw)) {
                return false;
            }
            System.out.println("Please enter 'y' or 'n'.");
        }
    }

    public PaymentMethod readPaymentMethod() {
        while (true) {
            System.out.println("Select payment method:");
            System.out.println("  1. CASH");
            System.out.println("  2. CARD");
            System.out.println("  3. BANK_TRANSFER");
            int choice = readInt("Choice");
            switch (choice) {
                case 1 -> {
                    return PaymentMethod.CASH;
                }
                case 2 -> {
                    return PaymentMethod.CARD;
                }
                case 3 -> {
                    return PaymentMethod.BANK_TRANSFER;
                }
                default -> System.out.println("Invalid choice. Please select 1, 2, or 3.");
            }
        }
    }
}
