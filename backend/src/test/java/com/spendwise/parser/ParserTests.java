package com.spendwise.parser;

import com.spendwise.model.TransactionType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParserTests {

    private final UpiNotificationParser upi = new UpiNotificationParser();
    private final SmsParser sms = new SmsParser();

    @Test
    void parsesPhonePeNotification() {
        var parsed = upi.parse(
                "com.phonepe.app",
                "Paid ₹120",
                "Paid to Swiggy UPI:123456789012",
                LocalDateTime.now()
        ).orElseThrow();

        assertEquals(new java.math.BigDecimal("120"), parsed.amount());
        assertEquals(TransactionType.DEBIT, parsed.type());
        assertEquals("PhonePe", parsed.upiApp());
        assertEquals("Swiggy", parsed.merchant());
        assertFalse(parsed.needsReview());
    }

    @Test
    void unrecognizedNotificationGoesToReview() {
        var parsed = upi.parse(
                "com.phonepe.app",
                "Payment update",
                "Something happened",
                LocalDateTime.now()
        ).orElseThrow();

        assertTrue(parsed.needsReview());
    }

    @Test
    void parsesBankSmsDebit() {
        var parsed = sms.parse(
                "VK-HDFCBK",
                "INR 1,500.00 debited from A/c XX1234 at Indian Oil on 10-03-26. UPI Ref 998877665544.",
                LocalDateTime.now()
        ).orElseThrow();

        assertEquals(new java.math.BigDecimal("1500.00"), parsed.amount());
        assertEquals(TransactionType.DEBIT, parsed.type());
        assertEquals("Indian Oil", parsed.merchant());
    }
}
