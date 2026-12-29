package com.example.chatemoji;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class SymbolBar {
    private static final int COLS = 10, ROWS = 6, SIZE = 16;
    private static final List<String> SYMBOLS = new ArrayList<>();
    private static int page = 0;
    private static boolean open = false;

    static {
        SYMBOLS.addAll(new java.util.LinkedHashSet<>(ChatEmoji.ICONS.values()));
        // Arrows, technical, shapes, misc symbols, dingbats, extra arrows
        int[][] ranges = {{0x2600, 0x27BF}, {0x2300, 0x23FF}, {0x25A0, 0x25FF},
                          {0x2190, 0x21FF}, {0x2B00, 0x2B59}};
        for (int[] r : ranges) {
            for (int c = r[0]; c <= r[1]; c++) {
                if (Character.isDefined(c)) SYMBOLS.add(Character.toString(c));
            }
        }
        SYMBOLS.add("\u0BBF");
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof ChatScreen) add(screen, width, height);
        });
    }

    private static void add(Screen screen, int width, int height) {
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
        Button toggle = Button.builder(Component.literal("\u263A"), b -> {
            open = !open;
            refresh(cells, prev, next);
        }).bounds(width - SIZE - 4, bottom + 2, SIZE, SIZE).build();

        var widgets = Screens.getWidgets(screen);
        widgets.addAll(cells);
        widgets.add(prev);
        widgets.add(next);
        widgets.add(toggle);
        refresh(cells, prev, next);
    }

    private static void turn(List<Button> cells, int direction) {
        int pages = (SYMBOLS.size() + COLS * ROWS - 1) / (COLS * ROWS);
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
            cell.visible = open && index < SYMBOLS.size();
            if (index < SYMBOLS.size()) cell.setMessage(Component.literal(SYMBOLS.get(index)));
        }
    }

    private static void insert(Screen screen, int slot) {
        int index = page * COLS * ROWS + slot;
        for (var child : screen.children()) {
            if (child instanceof EditBox input) {
                input.insertText(SYMBOLS.get(index));
                screen.setFocused(input);
                return;
            }
        }
    }
}
