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

    private static void read(ResourceManager manager, Identifier font, Set<String> icons, Set<Identifier> seen) {
        if (!seen.add(font)) return;
        Identifier file = Identifier.fromNamespaceAndPath(font.getNamespace(), "font/" + font.getPath() + ".json");
        for (var resource : manager.getResourceStack(file)) {
            try (var reader = resource.openAsReader()) {
                for (JsonElement element : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("providers")) {
                    JsonObject provider = element.getAsJsonObject();
                    String type = provider.get("type").getAsString();
                    if (type.equals("reference")) {
                        read(manager, Identifier.parse(provider.get("id").getAsString()), icons, seen);
                    } else if (type.equals("bitmap") && !resource.sourcePackId().equals("vanilla")) {
                        for (JsonElement row : provider.getAsJsonArray("chars")) {
                            row.getAsString().codePoints()
                                    .filter(c -> c != 0 && c != ' ')
                                    // only private-use characters, which is where custom icons live
                                    .filter(c -> Character.getType(c) == Character.PRIVATE_USE)
                                    .forEach(c -> icons.add(Character.toString(c)));
                        }
                    }
                }
            } catch (Exception e) {
                System.out.println("[chatemoji] could not read " + file + ": " + e);
            }
        }
    }
}
