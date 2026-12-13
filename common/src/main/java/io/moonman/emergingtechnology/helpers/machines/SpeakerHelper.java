package io.moonman.emergingtechnology.helpers.machines;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

/**
 * Provides useful methods for the Smart Speaker.
 * Ported from the 1.12.2 original (chat command listening is wired in the
 * plant-adapter/chat-hooks pass; the server comes in as a parameter so the
 * helper stays loader-neutral).
 */
public class SpeakerHelper {

    public static void handleCommand(String speakerName, int commandId, MinecraftServer server) {

        String message = "Sorry, I didn't understand that.";

        switch (commandId) {
            case 1:
                message = "Hi there!";
                break;
            default:
                break;
        }

        if (server != null) {
            server.getPlayerList().broadcastSystemMessage(
                Component.literal(message + " (" + commandId + ")"), false);
        }
    }

    public static int getCommandIdFromMessage(String message) {
        int commandId = 0;

        message = message.replaceAll("[^A-Za-z ]", "");

        for (String greeting : getGreetingStrings()) {
            if (messageEqualsWatchword(message, greeting)) {
                commandId = 1;
            }
        }

        return commandId;
    }

    private static List<String> getGreetingStrings() {
        ArrayList<String> greetings = new ArrayList<String>();

        greetings.add("hello");
        greetings.add("hi");
        greetings.add("hey");
        greetings.add("yo");
        greetings.add("sup");
        greetings.add("whassup");
        greetings.add("good day");
        greetings.add("good morning");
        greetings.add("good evening");

        return greetings;
    }

    private static boolean messageEqualsWatchword(String message, String watchword) {
        return message.replace(" ", "").equalsIgnoreCase(watchword.replace(" ", ""));
    }

    private SpeakerHelper() {
    }
}
