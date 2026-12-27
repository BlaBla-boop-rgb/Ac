package dev.actest;

import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Schalter "Unsterblich" im Menue, ganz ohne Befehle.
 * Setzt in der eigenen Einzelspielerwelt den Schutz, den auch der Kreativmodus hat.
 */
public final class GodMode implements ClientModInitializer {
    private static final int CHECK_TICKS = 10;

    private static volatile boolean enabled;
    private static int ticks;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(GodMode::tick);
    }

    static boolean isEnabled() {
        return enabled;
    }

    static void flip() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (mc.getSingleplayerServer() == null) {
            enabled = false;
            say(mc, "Unsterblich geht nur im Einzelspieler. Auf Servern berechnet der Server den Schaden.");
            return;
        }
        enabled = !enabled;
        apply(mc, enabled);
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.getSingleplayerServer() == null) {
            enabled = false; // Welt verlassen: wie alle Module wieder aus
            return;
        }
        // Nach Tod oder Spielmoduswechsel setzt Minecraft den Schutz zurueck.
        if (enabled && ++ticks >= CHECK_TICKS) {
            ticks = 0;
            apply(mc, true);
        }
    }

    private static void apply(Minecraft mc, boolean on) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID id = mc.player.getUUID();
        server.execute(() -> {
            try {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player == null || on != enabled) return;
                boolean wanted = on || player.isCreative() || player.isSpectator();
                if (player.getAbilities().invulnerable != wanted) {
                    player.getAbilities().invulnerable = wanted;
                    player.onUpdateAbilities();
                }
            } catch (LinkageError e) {
                enabled = false;
                e.printStackTrace();
                mc.execute(() -> say(mc, "Unsterblich passt nicht zu dieser Minecraft-Version: " + e.getMessage()));
            }
        });
    }

    private static void say(Minecraft mc, String text) {
        if (mc.player != null) mc.player.sendSystemMessage(Component.literal("[ACTest] " + text));
    }
}
