package dev.actest;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.network.chat.Component;

/** /giveitem &lt;Item&gt; [Anzahl] */
public final class GiveItem implements ClientModInitializer {
    private static final int MAX_COUNT = 6400;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
                dispatcher.register(ClientCommands.literal("giveitem")
                        .executes(ctx -> {
                            ctx.getSource().sendError(Component.literal("Benutzung: /giveitem <Item> [Anzahl]"));
                            return 0;
                        })
                        .then(ClientCommands.argument("item", ItemArgument.item(buildContext))
                                .executes(ctx -> give(ctx, 1))
                                .then(ClientCommands.argument("anzahl", IntegerArgumentType.integer(1, MAX_COUNT))
                                        .executes(ctx -> give(ctx, IntegerArgumentType.getInteger(ctx, "anzahl")))))));
    }

    private static int give(CommandContext<FabricClientCommandSource> ctx, int count) {
        String item = rawArgument(ctx, "item");
        Minecraft mc = ctx.getSource().getClient();
        IntegratedServer server = mc.getSingleplayerServer();

        if (server == null) {
            mc.getConnection().sendCommand("give @s " + item + " " + count);
            return 1;
        }

        String command = "give " + ctx.getSource().getPlayer().getScoreboardName() + " " + item + " " + count;
        server.execute(() -> server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSource(new Feedback(mc)), command));
        return 1;
    }

    private static String rawArgument(CommandContext<?> ctx, String name) {
        for (ParsedCommandNode<?> node : ctx.getNodes()) {
            if (node.getNode().getName().equals(name)) {
                return node.getRange().get(ctx.getInput());
            }
        }

        throw new IllegalStateException("Argument fehlt: " + name);
    }

    /** Leitet die Antwort des Welt-Servers in den eigenen Chat. */
    private record Feedback(Minecraft mc) implements CommandSource {
        @Override
        public void sendSystemMessage(Component message) {
            mc.execute(() -> {
                if (mc.player != null) {
                    mc.player.sendSystemMessage(message);
                }
            });
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }
    }
}
