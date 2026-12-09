package com.example.stock.cli;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Args {

    // a null value means the option was typed without a value, e.g. --low-stock
    private final Map<String, String> options;

    private Args(Map<String, String> options) {
        this.options = options;
    }

    /** Splits a line into words. Text inside double quotes stays together. */
    public static List<String> tokenize(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        boolean hasToken = false;
        for (char c : line.toCharArray()) {
            if (c == '"') {
                inQuotes = !inQuotes;
                hasToken = true;
            } else if (Character.isWhitespace(c) && !inQuotes) {
                if (hasToken) {
                    tokens.add(current.toString());
                    current.setLength(0);
                    hasToken = false;
                }
            } else {
                current.append(c);
                hasToken = true;
            }
        }
        if (inQuotes) {
            throw new UsageException("Missing closing quote");
        }
        if (hasToken) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    /** Turns ["--name", "Pen", "--low-stock"] into options. */
    public static Args parse(List<String> tokens) {
        Map<String, String> map = new HashMap<>();
        int i = 0;
        while (i < tokens.size()) {
            String token = tokens.get(i);
            if (!token.startsWith("--") || token.length() == 2) {
                throw new UsageException("Unexpected argument: " + token
                        + " (options look like --name value)");
            }
            String key = token.substring(2);
            if (map.containsKey(key)) {
                throw new UsageException("Option --" + key + " was given twice");
            }
            if (i + 1 < tokens.size() && !tokens.get(i + 1).startsWith("--")) {
                map.put(key, tokens.get(i + 1));
                i += 2;
            } else {
                map.put(key, null);
                i++;
            }
        }
        return new Args(map);
    }

    public String required(String name) {
        String value = optional(name);
        if (value == null) {
            throw new UsageException("Missing option --" + name);
        }
        return value;
    }

    public String optional(String name) {
        if (!options.containsKey(name)) {
            return null;
        }
        String value = options.get(name);
        if (value == null) {
            throw new UsageException("Option --" + name + " needs a value");
        }
        return value;
    }

    public boolean flag(String name) {
        return options.containsKey(name);
    }

    public int requiredInt(String name) {
        return toInt(name, required(name));
    }

    public Integer optionalInt(String name) {
        String value = optional(name);
        return value == null ? null : toInt(name, value);
    }

    public double requiredDouble(String name) {
        String value = required(name);
        try {
            double number = Double.parseDouble(value.trim());
            if (!Double.isFinite(number)) {
                throw new UsageException("--" + name + " must be a normal number, got: " + value);
            }
            return number;
        } catch (NumberFormatException e) {
            throw new UsageException("--" + name + " must be a number, got: " + value);
        }
    }

    private static int toInt(String name, String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new UsageException("--" + name + " must be a whole number, got: " + value);
        }
    }
}