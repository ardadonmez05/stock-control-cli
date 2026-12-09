package com.example.stock;

import static org.junit.jupiter.api.Assertions.*;

import com.example.stock.cli.Args;
import com.example.stock.cli.Command;
import com.example.stock.cli.CommandRegistry;
import com.example.stock.cli.UsageException;
import java.util.List;
import org.junit.jupiter.api.Test;

class CommandRegistryTest {

    static class Sample {
        @Command(name = "hello", usage = "--who <name>", description = "Say hello")
        String hello(Args args) {
            return "hi " + args.required("who");
        }

        @Command(name = "big thing", description = "A two-word command")
        String bigThing(Args args) {
            return "two words";
        }
    }

    static class Broken {
        @Command(name = "bad", description = "Wrong signature")
        String bad() {
            return "";
        }
    }

    private CommandRegistry registry() {
        CommandRegistry registry = new CommandRegistry();
        registry.register(new Sample());
        return registry;
    }

    @Test
    void annotatedMethodIsFoundAndRun() {
        assertEquals("hi Ada", registry().execute(List.of("hello", "--who", "Ada")));
    }

    @Test
    void twoWordCommandIsMatched() {
        assertEquals("two words", registry().execute(List.of("big", "thing")));
    }

    @Test
    void unknownCommandRejected() {
        assertThrows(UsageException.class, () -> registry().execute(List.of("nope")));
    }

    @Test
    void wrongSignatureRejectedAtRegistration() {
        assertThrows(IllegalStateException.class, () -> new CommandRegistry().register(new Broken()));
    }

    @Test
    void helpListsRegisteredCommands() {
        String help = registry().help();
        assertTrue(help.contains("hello --who <name>"));
        assertTrue(help.contains("big thing"));
    }
}