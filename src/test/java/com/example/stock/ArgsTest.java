package com.example.stock;

import static org.junit.jupiter.api.Assertions.*;

import com.example.stock.cli.Args;
import com.example.stock.cli.UsageException;
import java.util.List;
import org.junit.jupiter.api.Test;

class ArgsTest {

    @Test
    void quotedTextStaysTogether() {
        assertEquals(List.of("product", "add", "--name", "Blue Pen", "--sku", "PEN"),
                Args.tokenize("product add --name \"Blue Pen\" --sku PEN"));
    }

    @Test
    void unclosedQuoteRejected() {
        assertThrows(UsageException.class, () -> Args.tokenize("a --name \"Blue"));
    }

    @Test
    void valuesAndFlagsAreRead() {
        Args args = Args.parse(List.of("--name", "Pen", "--low-stock"));
        assertEquals("Pen", args.required("name"));
        assertTrue(args.flag("low-stock"));
        assertFalse(args.flag("other"));
    }

    @Test
    void missingRequiredOptionRejected() {
        assertThrows(UsageException.class, () -> Args.parse(List.of()).required("name"));
    }

    @Test
    void optionWithoutValueRejectedWhenValueIsNeeded() {
        assertThrows(UsageException.class, () -> Args.parse(List.of("--name")).required("name"));
    }

    @Test
    void notAWholeNumberRejected() {
        Args args = Args.parse(List.of("--id", "abc"));
        assertThrows(UsageException.class, () -> args.requiredInt("id"));
    }

    @Test
    void nanPriceRejected() {
        Args args = Args.parse(List.of("--price", "NaN"));
        assertThrows(UsageException.class, () -> args.requiredDouble("price"));
    }

    @Test
    void duplicateOptionRejected() {
        assertThrows(UsageException.class, () -> Args.parse(List.of("--id", "1", "--id", "2")));
    }

    @Test
    void looseWordRejected() {
        assertThrows(UsageException.class, () -> Args.parse(List.of("pen")));
    }
}