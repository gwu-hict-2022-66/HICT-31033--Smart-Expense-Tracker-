package com.example.smartexpensetracker;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class TransactionDataTest {
    @Test
    public void normalizesTransactionTypesAndLegacyCategories() {
        assertEquals("INCOME", TransactionData.normalizeType("Income"));
        assertEquals("EXPENSE", TransactionData.normalizeType("EXPENSE"));
        assertEquals("Food", TransactionData.canonicalCategory("Food"));
        assertEquals("Other", TransactionData.canonicalCategory("Education"));
    }
}
