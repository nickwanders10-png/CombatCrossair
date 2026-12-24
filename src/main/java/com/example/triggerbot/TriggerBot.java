package com.example.triggerbot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class TriggerBot implements ClientModInitializer {
    private boolean enabled = false;
    private KeyBinding toggleKey;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.triggerbot.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                KeyBinding.Category.create(Identifier.of("triggerbot", "main"))
        ));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null || client.interactionManager == null) return;

        while (toggleKey.wasPressed()) {
            enabled = !enabled;
            client.player.sendMessage(Text.literal("TriggerBot: " + (enabled ? "ON" : "OFF")), true);
        }

        // Don't attack while off, in a menu, spectating, or eating/blocking
        if (!enabled || client.currentScreen != null) return;
        if (client.player.isSpectator() || client.player.isUsingItem()) return;

        // targetedEntity already respects reach and walls
        if (!(client.targetedEntity instanceof PlayerEntity target)) return;
        if (!target.isAlive() || target.isSpectator()) return;

        // Max 3 blocks, measured from your eyes to the closest point of their hitbox
        if (target.getBoundingBox().squaredMagnitude(client.player.getEyePos()) > 3.0 * 3.0) return;

        // Wait for a full attack cooldown so each hit does full damage
        if (client.player.getAttackCooldownProgress(0.0f) < 1.0f) return;

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
    }
}
