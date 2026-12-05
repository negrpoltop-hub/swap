package com.example.spearswap;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class SpearSwapClient implements ClientModInitializer {
    private static KeyMapping swapKey;
    private static KeyMapping fasterKey;
    private static KeyMapping slowerKey;

    private boolean wasDown = false;
    private static boolean active = false;
    private int previousSlot = -1;
    private int counter = 0;
    private int spearSlot = -1;
    private boolean jabbed = false;

    /** Нужно ли сейчас красить копьё в белый (используется миксином). */
    public static boolean isWhite() {
        return active && SpearSwapConfig.whiteSpear;
    }

    @Override
    public void onInitializeClient() {
        SpearSwapConfig.load();

        KeyMapping.Category cat =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("spearswap", "main"));

        swapKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.spearswap.toggle", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_GRAVE_ACCENT, cat)); // Ё / ~ / `
        fasterKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.spearswap.faster", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_BRACKET, cat));
        slowerKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.spearswap.slower", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_LEFT_BRACKET, cat));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            wasDown = false;
            active = false;
            return;
        }

        // Настройка скорости клавишами ] и [
        while (fasterKey.consumeClick()) changeInterval(player, -1);
        while (slowerKey.consumeClick()) changeInterval(player, +1);

        boolean down = swapKey.isDown();
        if (down && !wasDown) onPress(player);
        if (!down && wasDown) onRelease(player);
        wasDown = down;

        // Повтор выпада, пока клавиша зажата
        if (active && down && mc.screen == null) {
            var inv = player.getInventory();
            if (SpearSwapConfig.quickSwap && previousSlot >= 0 && spearSlot >= 0) {
                // Быстрый свап: копьё в руке только на момент выпада
                if (jabbed) {
                    inv.setSelectedSlot(previousSlot);
                    jabbed = false;
                }
                counter++;
                if (counter >= SpearSwapConfig.lungeIntervalTicks) {
                    counter = 0;
                    inv.setSelectedSlot(spearSlot);
                    KeyMapping.click(InputConstants.getKey(mc.options.keyAttack.saveString()));
                    jabbed = true;
                }
            } else if (SpearSwap.isSpear(player.getMainHandItem())) {
                counter++;
                if (counter >= SpearSwapConfig.lungeIntervalTicks) {
                    counter = 0;
                    KeyMapping.click(InputConstants.getKey(mc.options.keyAttack.saveString()));
                }
            }
        }
    }

    private void onPress(LocalPlayer player) {
        if (!SpearSwap.isAllowed(player.getName().getString())) return;
        // Режим работает только там, где мод установлен и на сервере
        // (одиночная игра или свой сервер с модом).
        if (!ClientPlayNetworking.canSend(SpearModePayload.TYPE)) {
            player.displayClientMessage(Component.literal(
                    "Spear Swap: на этом сервере нет мода, режим отключён"), true);
            return;
        }
        var inv = player.getInventory();
        int current = inv.getSelectedSlot();
        previousSlot = -1;
        spearSlot = -1;
        jabbed = false;

        if (SpearSwap.isSpear(inv.getItem(current))) {
            spearSlot = current;
        } else {
            int found = -1;
            for (int i = 0; i < 9; i++) {
                if (SpearSwap.isSpear(inv.getItem(i))) { found = i; break; }
            }
            if (found < 0) return;
            previousSlot = current;
            spearSlot = found;
            inv.setSelectedSlot(found);
        }
        active = true;
        counter = SpearSwapConfig.lungeIntervalTicks; // первый выпад сразу
        ClientPlayNetworking.send(new SpearModePayload(true));
    }

    private void onRelease(LocalPlayer player) {
        if (!active) return;
        active = false;
        if (SpearSwapConfig.swapBackOnRelease && previousSlot >= 0) {
            player.getInventory().setSelectedSlot(previousSlot);
        }
        previousSlot = -1;
        spearSlot = -1;
        jabbed = false;
        ClientPlayNetworking.send(new SpearModePayload(false));
    }

    private void changeInterval(LocalPlayer player, int delta) {
        SpearSwapConfig.lungeIntervalTicks = SpearSwapConfig.clamp(SpearSwapConfig.lungeIntervalTicks + delta);
        SpearSwapConfig.save();
        player.displayClientMessage(Component.literal(
                "Spear Swap: выпад каждые " + SpearSwapConfig.lungeIntervalTicks + " тик."), true);
    }
}
