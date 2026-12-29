package com.example.chatemoji;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;

public class ChatEmoji implements ClientModInitializer {
    private static final Map<String, String> EMOJIS = Map.ofEntries(
        Map.entry(":clock:", "\u23F0"),
        Map.entry(":rewind:", "\u23EA"),
        Map.entry(":forward:", "\u23E9"),
        Map.entry(":heart:", "\u2764"),
        Map.entry(":star:", "\u2B50"),
        Map.entry(":skull:", "\u2620"),
        Map.entry(":sword:", "\u2694"),
        Map.entry(":pick:", "\u26CF"),
        Map.entry(":crown:", "\u265B"),
        Map.entry(":check:", "\u2714"),
        Map.entry(":cross:", "\u2716"),
        Map.entry(":warn:", "\u26A0"),
        Map.entry(":zap:", "\u26A1"),
        Map.entry(":coin:", "\u26C3"),
        Map.entry(":mail:", "\u2709"),
        Map.entry(":music:", "\u266B"),
        Map.entry(":smile:", "\u263A"),
        Map.entry(":sad:", "\u2639"),
        Map.entry(":sun:", "\u2600"),
        Map.entry(":snow:", "\u2744"),
        Map.entry(":arrow:", "\u27A4"),
        Map.entry(":diamond:", "\u2666"),
        Map.entry(":flag:", "\u2691"),
        Map.entry(":hourglass:", "\u231B"),
        Map.entry(":phone:", "\u260E"),
        Map.entry(":swirl:", "\u0BBF")
    );

    @Override
    public void onInitializeClient() {
        SymbolBar.register();
        ClientSendMessageEvents.MODIFY_CHAT.register(ChatEmoji::replace);
        ClientSendMessageEvents.MODIFY_COMMAND.register(ChatEmoji::replace);
    }

    static final Map<String, String> ICONS = load();
    static int size = 0; // 0 small, 1 medium, 2 large, 3 mega
    private static final Map<String, String[]> SIZES = loadSizes();

    private static Map<String, String[]> loadSizes() {
        Map<String, String[]> map = new LinkedHashMap<>();
        try (var in = ChatEmoji.class.getResourceAsStream("/chatemoji_sizes.tsv")) {
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] parts = line.strip().split("\t");
                if (parts.length == 4) map.put(parts[0], parts);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return map;
    }

    static String sized(String symbol) {
        String[] versions = SIZES.get(symbol);
        return versions == null ? symbol : versions[size];
    }

    private static final Pattern CODE = Pattern.compile(":([a-z0-9_+-]+):");

    private static Map<String, String> load() {
        Map<String, String> map = new LinkedHashMap<>();
        try (var in = ChatEmoji.class.getResourceAsStream("/chatemoji_codes.tsv")) {
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] parts = line.strip().split("\t");
                if (parts.length == 2) map.put(parts[0], parts[1]);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return map;
    }

    private static String replace(String text) {
        return CODE.matcher(text).replaceAll(m -> {
            String found = ICONS.get(m.group(1));
            if (found == null) found = EMOJIS.get(m.group());
            return Matcher.quoteReplacement(found != null ? sized(found) : m.group());
        });
    }
}
