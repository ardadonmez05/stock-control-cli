package com.example.stock.cli;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class CommandRegistry {

    public record Entry(String name, String usage, String description,
                        Method method, Object target) {}

    private final Map<String, Entry> commands = new TreeMap<>();

    /** Finds all @Command methods of the object. They must look like: String name(Args args). */
    public void register(Object handler) {
        for (Method method : handler.getClass().getDeclaredMethods()) {
            Command command = method.getAnnotation(Command.class);
            if (command == null) {
                continue;
            }
            if (method.getParameterCount() != 1
                    || method.getParameterTypes()[0] != Args.class
                    || method.getReturnType() != String.class) {
                throw new IllegalStateException(
                        "@Command method must be 'String name(Args args)': " + method);
            }
            method.setAccessible(true);
            commands.put(command.name(), new Entry(command.name(), command.usage(),
                    command.description(), method, handler));
        }
    }

    /** Runs the command named by the first one or two words and returns its output text. */
    public String execute(List<String> tokens) {
        Entry entry = null;
        int used = 0;
        for (int words = Math.min(2, tokens.size()); words >= 1 && entry == null; words--) {
            entry = commands.get(String.join(" ", tokens.subList(0, words)));
            used = words;
        }
        if (entry == null) {
            throw new UsageException("Unknown command: " + String.join(" ", tokens)
                    + " (type 'help' to see all commands)");
        }
        Args args = Args.parse(tokens.subList(used, tokens.size()));
        try {
            return (String) entry.method().invoke(entry.target(), args);
        } catch (InvocationTargetException e) {
            // the handler threw: give the shell the original exception
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public String help() {
        StringBuilder text = new StringBuilder("Commands:\n");
        for (Entry entry : commands.values()) {
            text.append("  ").append(entry.name());
            if (!entry.usage().isEmpty()) {
                text.append(' ').append(entry.usage());
            }
            text.append("\n      ").append(entry.description()).append('\n');
        }
        text.append("  help\n      Show this list\n");
        text.append("  exit\n      Leave the program");
        return text.toString();
    }
}