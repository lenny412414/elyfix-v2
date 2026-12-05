package com.example.elyfix;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ElyFixClient implements ClientModInitializer {
    private static final int CHEST_SLOT = 6; // Brustplatten-Slot im Spielerinventar
    private static KeyBinding swapKey;

    private boolean pending = false;
    private boolean wantElytra = false;
    private int retries = 0;
    private int cooldown = 0;

    @Override
    public void onInitializeClient() {
        swapKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.elyfix.swap",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                KeyBinding.Category.create(Identifier.of("elyfix", "main"))
        ));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.interactionManager == null) return;

        while (swapKey.wasPressed()) {
            boolean wearingElytra = player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
            wantElytra = !wearingElytra;
            retries = 0;
            cooldown = 0;
            pending = true;
        }

        if (!pending) return;
        if (cooldown > 0) { cooldown--; return; }

        boolean wearingElytra = player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
        if (wearingElytra == wantElytra) { pending = false; return; }
        if (retries >= 5) { pending = false; return; }

        if (doSwap(client, player)) {
            retries++;
            cooldown = 3;
        } else {
            pending = false;
        }
    }

    private boolean doSwap(MinecraftClient client, ClientPlayerEntity player) {
        PlayerScreenHandler handler = player.playerScreenHandler;
        int source = -1;

        for (int i = 9; i <= 44; i++) {
            ItemStack s = handler.getSlot(i).getStack();
            if (s.isEmpty()) continue;
            if (wantElytra) {
                if (s.isOf(Items.ELYTRA) && s.getDamage() < s.getMaxDamage() - 1) { source = i; break; }
            } else {
                if (s.isIn(ItemTags.CHEST_ARMOR)) { source = i; break; }
            }
        }
        if (source == -1) return false;

        int id = handler.syncId;
        var im = client.interactionManager;
        im.clickSlot(id, source, 0, SlotActionType.PICKUP, player);
        im.clickSlot(id, CHEST_SLOT, 0, SlotActionType.PICKUP, player);
        im.clickSlot(id, source, 0, SlotActionType.PICKUP, player);
        return true;
    }
}
