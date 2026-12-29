package com.example.chatemoji;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;

public class ChatEmoji implements ClientModInitializer {
    private static final Map<String, String> EMOJIS = Map.ofEntries(
        Map.entry(":clock:", "\u231A"),
        Map.entry(":rewind:", "\u25C0\u25C0"),
        Map.entry(":forward:", "\u25B6\u25B6"),
        Map.entry(":heart:", "\u2764"),
        Map.entry(":star:", "\u2605"),
        Map.entry(":skull:", "\u2620"),
        Map.entry(":sword:", "\u2694"),
        Map.entry(":crown:", "\u265B"),
        Map.entry(":check:", "\u2714"),
        Map.entry(":cross:", "\u2716"),
        Map.entry(":warn:", "\u26A0"),
        Map.entry(":zap:", "\u26A1"),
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
        Map.entry(":phone:", "\u260E")
    );

    @Override
    public void onInitializeClient() {
        ServerIcons.register();
        SymbolBar.register();
        ClientSendMessageEvents.MODIFY_CHAT.register(ChatEmoji::replace);
        ClientSendMessageEvents.MODIFY_COMMAND.register(ChatEmoji::replace);
    }

    private static final Pattern CODE = Pattern.compile(":([a-z]+):");

    static String names(String symbol) {
        StringBuilder all = new StringBuilder();
        EMOJIS.forEach((code, value) -> {
            if (value.equals(symbol)) all.append(code).append(' ');
        });
        return all.toString();
    }

    private static String replace(String text) {
        return CODE.matcher(text).replaceAll(
                m -> Matcher.quoteReplacement(EMOJIS.getOrDefault(m.group(), m.group())));
    }
}
