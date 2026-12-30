package com.example.chatemoji;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;

public class ChatEmoji implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ServerIcons.register();
        SymbolBar.register();
        ClientSendMessageEvents.MODIFY_CHAT.register(Symbols::replace);
        ClientSendMessageEvents.MODIFY_COMMAND.register(Symbols::replace);
    }
}
