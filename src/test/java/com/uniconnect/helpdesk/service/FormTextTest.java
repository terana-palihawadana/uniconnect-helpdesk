package com.uniconnect.helpdesk.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class FormTextTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\r\n\t"})
    void blankTextIsRejectedOnlyWhenRequired(String blank) {
        var error = assertThrows(IllegalArgumentException.class, () -> FormText.required("Title", blank, 10));
        assertEquals("Title cannot be empty.", error.getMessage());
        assertNull(FormText.optional("Comment", blank, 10));
    }

    @Test
    void textOverTheLimitIsRejected() {
        assertEquals("1234567890", FormText.required("Title", " 1234567890 ", 10));
        var error = assertThrows(IllegalArgumentException.class, () -> FormText.required("Title", "12345678901", 10));
        assertEquals("Title must be 10 characters or fewer.", error.getMessage());
    }

    @Test
    void aLineBreakCountsAsOneCharacter() {
        assertEquals("a\nb", FormText.required("Reply", "a\r\nb", 3));
    }
}
