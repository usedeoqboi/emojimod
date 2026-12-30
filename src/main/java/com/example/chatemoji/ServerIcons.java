package com.example.chatemoji;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/** Finds characters that loaded (non-vanilla) packs add to the default font. */
final class ServerIcons {
    /** Icons found during the last loading screen. */
    static final Set<String> ICONS = new LinkedHashSet<>();

    static void register() {
        // Runs on every resource reload: startup, joining (server pack) and leaving
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                Identifier.fromNamespaceAndPath("chatemoji", "server_icons"),
                (ResourceManagerReloadListener) manager -> {
                    ICONS.clear();
                    read(manager, Identifier.parse("minecraft:default"), ICONS, new LinkedHashSet<>());
                    System.out.println("[chatemoji] found " + ICONS.size() + " pack icons");
                });
    }

    /** Skips menu backgrounds and overlays, which are much taller than a chat line. */
    private static boolean isChatSized(JsonObject provider) {
        int height = provider.has("height") ? provider.get("height").getAsInt() : 8;
        int ascent = provider.get("ascent").getAsInt();
        return height > 0 && height <= 32 && ascent >= -16;
    }

    private static void readProvider(ResourceManager manager, JsonObject provider, String pack,
                                     Set<String> icons, Set<Identifier> seen) {
        String type = provider.get("type").getAsString();
        if (type.equals("reference")) {
            read(manager, Identifier.parse(provider.get("id").getAsString()), icons, seen);
        } else if (type.equals("bitmap") && pack.startsWith("server") && isChatSized(provider)) {
            for (JsonElement row : provider.getAsJsonArray("chars")) {
                row.getAsString().codePoints()
                        // skip normal letters that a pack may restyle; icons sit higher up
                        .filter(c -> c > 127 && !Character.isWhitespace(c) && (c > 0x2000 || !Character.isLetter(c)))
                        .forEach(c -> icons.add(Character.toString(c)));
            }
        }
    }

    private static void read(ResourceManager manager, Identifier font, Set<String> icons, Set<Identifier> seen) {
        if (!seen.add(font)) return;
        Identifier file = Identifier.fromNamespaceAndPath(font.getNamespace(), "font/" + font.getPath() + ".json");
        for (var resource : manager.getResourceStack(file)) {
            try (var reader = resource.openAsReader()) {
                System.out.println("[chatemoji] font " + font + " from pack: " + resource.sourcePackId());
                for (JsonElement element : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("providers")) {
                    try { // one bad entry must not stop the others
                        readProvider(manager, element.getAsJsonObject(), resource.sourcePackId(), icons, seen);
                    } catch (Exception e) {
                        System.out.println("[chatemoji] skipped an entry in " + file + ": " + e);
                    }
                }
            } catch (Exception e) {
                System.out.println("[chatemoji] could not read " + file + ": " + e);
            }
        }
    }
}
