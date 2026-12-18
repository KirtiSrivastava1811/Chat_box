package com.example.myapplicationto

import org.junit.Assert.*
import org.junit.Test

class PhoneBookTest {
    @Test fun duplicateFormatsMergeAndKeepFavourite() {
        val a = ContactPreview("Kirti", "98765 43210", "+919876543210")
        val b = a.copy(phone = "+91 98765 43210", starred = true)
        val other = a.copy(phone = "9000000000", key = "+919000000000")
        assertEquals(listOf(a.copy(starred = true), other), mergeContacts(listOf(a, b, other)))
    }

    @Test fun searchByNameNumberOrKeypad() {
        val a = ContactPreview("Kirti", "98765 43210", "+919876543210")
        assertTrue(a.matches("kir"))
        assertTrue(a.matches("54784"))
        assertTrue(a.matches("+91 987"))
        assertFalse(a.matches("99999"))
        assertFalse(a.matches("other9"))
    }
}
