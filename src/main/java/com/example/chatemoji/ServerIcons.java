package com.example.chatemoji;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Finds characters that loaded (non-vanilla) packs add to the default font. */
final class ServerIcons {
    static Set<String> find(Minecraft client) {
        Set<String> icons = new LinkedHashSet<>();
        read(client, Identifier.parse("minecraft:default"), icons, new LinkedHashSet<>());
        return icons;
    }

    private static void read(Minecraft client, Identifier font, Set<String> icons, Set<Identifier> seen) {
        if (!seen.add(font)) return;
        Identifier file = Identifier.fromNamespaceAndPath(font.getNamespace(), "font/" + font.getPath() + ".json");
        for (var resource : client.getResourceManager().getResourceStack(file)) {
            try (var reader = resource.openAsReader()) {
                for (JsonElement element : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("providers")) {
                    JsonObject provider = element.getAsJsonObject();
                    String type = provider.get("type").getAsString();
                    if (type.equals("reference")) {
                        read(client, Identifier.parse(provider.get("id").getAsString()), icons, seen);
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
