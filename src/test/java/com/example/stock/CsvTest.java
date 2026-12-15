package com.example.stock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import com.example.stock.storage.Csv;

class CsvTest {

    @Test
    void plainFieldsAreJoinedWithCommas() {
        assertEquals("1,Pen,Office", Csv.format(List.of("1", "Pen", "Office")));
    }

    @Test
    void commasAndQuotesSurviveARoundTrip() {
        List<String> fields = List.of("1", "Acme, Inc.", "Ali \"The Boss\"", "");
        assertEquals(fields, Csv.parse(Csv.format(fields)));
    }

    @Test
    void emptyFieldsAreKept() {
        assertEquals(List.of("a", "", "c", ""), Csv.parse("a,,c,"));
    }

    @Test
    void lineBreaksBecomeSpaces() {
        assertEquals("a b", Csv.format(List.of("a\nb")));
    }

    @Test
    void unclosedQuoteRejected() {
        assertThrows(IllegalArgumentException.class, () -> Csv.parse("1,\"Acme,x"));
    }
}