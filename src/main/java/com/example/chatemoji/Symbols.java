package com.example.chatemoji;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Loads symbols.txt and codes.txt, and swaps :codes: for symbols. */
final class Symbols {
    static final List<String> MENU = new ArrayList<>();
    private static final Map<String, String> CODES = new LinkedHashMap<>();
    private static final Pattern CODE = Pattern.compile(":([a-z0-9_]+):");

    static {
        read("/symbols.txt").codePoints().filter(c -> !Character.isWhitespace(c))
                .forEach(c -> MENU.add(Character.toString(c)));
        read("/codes.txt").lines().map(line -> line.strip().split("\\s+"))
                .filter(parts -> parts.length == 2)
                .forEach(parts -> CODES.put(parts[0], parts[1]));
    }

    private static String read(String path) {
        try (var in = Symbols.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String names(String symbol) {
        StringBuilder all = new StringBuilder();
        CODES.forEach((code, value) -> {
            if (value.equals(symbol)) all.append(code).append(' ');
        });
        return all.toString();
    }

    static String replace(String text) {
        return CODE.matcher(text).replaceAll(
                m -> Matcher.quoteReplacement(CODES.getOrDefault(m.group(1), m.group())));
    }
}
