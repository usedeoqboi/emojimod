package com.example.chatemoji;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class SymbolBar {
    private static final int COLS = 10, ROWS = 6, SIZE = 16;
    private static final List<String> SYMBOLS = new ArrayList<>();
    private static final Set<String> serverIcons = new LinkedHashSet<>();
    private static final List<String> shown = new ArrayList<>();
    private static String query = "";
    private static int page = 0;
    private static boolean open = false;
    private static boolean serverOnly = false;

    static {
        // Common older symbols only, so other players' games can draw them
        "★☆❤♥♦♣♠☺☻☹☠☢☣☮☯⚔⚠⚡♔♕♚♛♜♞✔✖✚✦✪✯❄☀☁☂☃☄☎✉✂✎✏♩♪♫⚑⚐←↑→↓↔➤▲▼▶◀●○■□◆◇⌛⚒⚓⚙".codePoints().forEach(c -> SYMBOLS.add(Character.toString(c)));
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof ChatScreen) add(client, screen, width, height);
        });
    }

    private static void add(Minecraft client, Screen screen, int width, int height) {
        open = false; // every new chat starts with the menu closed
        // Before any key is handled, move focus off our buttons so Enter/Space can't press them
        ScreenKeyboardEvents.allowKeyPress(screen).register((current, event) -> {
            if (current.getFocused() instanceof Button) {
                for (var child : current.children()) {
                    if (child instanceof EditBox input) {
                        current.setFocused(input);
                        break;
                    }
                }
            }
            // Enter while typing a search must not send the chat line
            boolean enter = event.key() == 257 || event.key() == 335;
            return !(enter && current.getFocused() instanceof EditBox box
                    && box.getMessage().getString().equals("Search"));
        });
        serverIcons.clear();
        serverIcons.addAll(ServerIcons.ICONS);
        List<Button> cells = new ArrayList<>();
        int left = width - COLS * SIZE - 4;
        int bottom = height - 34;
        int top = bottom - ROWS * SIZE;

        for (int i = 0; i < COLS * ROWS; i++) {
            final int slot = i;
            cells.add(Button.builder(Component.empty(), b -> insert(screen, slot))
                    .bounds(left + i % COLS * SIZE, top + i / COLS * SIZE, SIZE, SIZE).build());
        }
        Button prev = Button.builder(Component.literal("<"), b -> turn(cells, -1))
                .bounds(left, top - SIZE, SIZE, SIZE).build();
        Button next = Button.builder(Component.literal(">"), b -> turn(cells, 1))
                .bounds(left + SIZE, top - SIZE, SIZE, SIZE).build();

        EditBox search = new EditBox(client.font, left + 2 * SIZE + 2, top - SIZE,
                (COLS - 2) * SIZE - 2, SIZE, Component.literal("Search"));
        search.setHint(Component.literal("Search..."));
        search.setValue(query);
        search.setResponder(text -> {
            query = text;
            page = 0;
            filter();
            label(cells);
        });

        Button allTab = Button.builder(Component.literal("All"), b -> showTab(false, cells))
                .bounds(left, top - 2 * SIZE, COLS * SIZE / 2, SIZE).build();
        Button serverTab = Button.builder(Component.literal("Server (" + serverIcons.size() + ")"),
                        b -> showTab(true, cells))
                .bounds(left + COLS * SIZE / 2, top - 2 * SIZE, COLS * SIZE / 2, SIZE).build();
        allTab.visible = open;
        serverTab.visible = open;

        Button toggle = Button.builder(Component.literal("\u263A"), b -> {
            open = !open;
            search.visible = open;
            allTab.visible = open;
            serverTab.visible = open;
            refresh(cells, prev, next);
        }).bounds(width - SIZE - 4, bottom + 2, SIZE, SIZE).build();

        var widgets = Screens.getWidgets(screen);
        widgets.add(search);
        widgets.add(allTab);
        widgets.add(serverTab);
        widgets.addAll(cells);
        widgets.add(prev);
        widgets.add(next);
        widgets.add(toggle);
        search.visible = open;
        filter();
        refresh(cells, prev, next);
    }

    private static void showTab(boolean server, List<Button> cells) {
        serverOnly = server;
        page = 0;
        filter();
        label(cells);
    }

    private static void filter() {
        String q = query.toLowerCase(Locale.ROOT).replace(":", "").strip();
        shown.clear();
        List<String> all = new ArrayList<>(serverIcons); // server icons come first
        if (!serverOnly) all.addAll(SYMBOLS);
        for (String symbol : all) {
            if (q.isEmpty() || names(symbol).contains(q)) shown.add(symbol);
        }
    }

    private static String names(String symbol) {
        StringBuilder all = new StringBuilder();
        if (serverIcons.contains(symbol)) all.append("server ");
        all.append(ChatEmoji.names(symbol));
        String unicode = Character.getName(symbol.codePointAt(0));
        if (unicode != null) all.append(unicode.toLowerCase(Locale.ROOT));
        return all.toString();
    }

    private static void turn(List<Button> cells, int direction) {
        int pages = Math.max(1, (shown.size() + COLS * ROWS - 1) / (COLS * ROWS));
        page = Math.floorMod(page + direction, pages);
        label(cells);
    }

    private static void refresh(List<Button> cells, Button prev, Button next) {
        prev.visible = open;
        next.visible = open;
        label(cells);
    }

    private static void label(List<Button> cells) {
        for (int i = 0; i < cells.size(); i++) {
            int index = page * cells.size() + i;
            Button cell = cells.get(i);
            cell.visible = open && index < shown.size();
            if (index < shown.size()) cell.setMessage(Component.literal(shown.get(index)));
        }
    }

    private static void insert(Screen screen, int slot) {
        int index = page * COLS * ROWS + slot;
        for (var child : screen.children()) {
            if (child instanceof EditBox input) {
                input.insertText(shown.get(index));
                screen.setFocused(input);
                return;
            }
        }
    }
}
