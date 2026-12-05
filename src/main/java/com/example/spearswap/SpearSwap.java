package com.example.spearswap;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SpearSwap implements ModInitializer {
    private static final class Saved {
        int food;
        float saturation;
    }

    /** Мод работает только у этого игрока. */
    public static final String ALLOWED_PLAYER = "ytka_4456";

    public static boolean isAllowed(String name) {
        return ALLOWED_PLAYER.equalsIgnoreCase(name);
    }

    private static final Map<UUID, Saved> ACTIVE = new HashMap<>();

    public static boolean isSpear(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("_spear");
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(SpearModePayload.TYPE, SpearModePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(SpearModePayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (!isAllowed(player.getName().getString())) {
                ACTIVE.remove(player.getUUID());
                return;
            }
            if (payload.active()) {
                Saved s = new Saved();
                FoodData fd = player.getFoodData();
                s.food = fd.getFoodLevel();
                s.saturation = fd.getSaturationLevel();
                ACTIVE.put(player.getUUID(), s);
            } else {
                ACTIVE.remove(player.getUUID());
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                ACTIVE.remove(handler.getPlayer().getUUID()));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ACTIVE.isEmpty()) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                Saved s = ACTIVE.get(player.getUUID());
                if (s == null) continue;
                FoodData fd = player.getFoodData();
                // Голод не падает, пока режим включён (копьё может быть в руке лишь на миг)
                if (fd.getFoodLevel() < s.food) fd.setFoodLevel(s.food);
                else s.food = fd.getFoodLevel();
                if (fd.getSaturationLevel() < s.saturation) fd.setSaturation(s.saturation);
                else s.saturation = fd.getSaturationLevel();
            }
        });
    }
}
