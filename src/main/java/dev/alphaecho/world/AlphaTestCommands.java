package dev.alphaecho.world;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.alphaecho.AlphaEchoMod;
import dev.alphaecho.network.AlphaNetwork;
import dev.alphaecho.network.EchoPacket;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Удобный набор команд /test для мгновенной проверки ВСЕХ функций мода Alpha Echo.
 */
@Mod.EventBusSubscriber(modid = AlphaEchoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AlphaTestCommands {
    private AlphaTestCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        var root = Commands.literal("test").requires(src -> src.hasPermission(2));

        String[] simpleEvents = {"fog", "sky", "blood", "glitch", "watcher", "smile", "steps", "hum", "torch", "sign", "chat"};
        for (String ev : simpleEvents) {
            root = root.then(Commands.literal(ev).executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                boolean ok = AnomalyDirector.triggerEvent(player.serverLevel(), player, ev);
                ctx.getSource().sendSuccess(() -> Component.literal("[TEST] Событие: " + ev), false);
                return ok ? 1 : 0;
            }));
        }

        root = root
                .then(Commands.literal("decay")
                        .then(Commands.argument("stage", StringArgumentType.word()).executes(ctx -> {
                            String raw = StringArgumentType.getString(ctx, "stage");
                            int stage;
                            if (raw.equalsIgnoreCase("auto")) {
                                stage = -1;
                            } else {
                                try {
                                    stage = Math.max(0, Math.min(4, Integer.parseInt(raw)));
                                } catch (NumberFormatException e) {
                                    ctx.getSource().sendSuccess(() -> Component.literal("[TEST] Используй: /test decay <auto|0|1|2|3|4>"), false);
                                    return 0;
                                }
                            }
                            AnomalyDirector.setForcedDecayStage(stage);
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (stage >= 3) {
                                AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.DECAY_SYNC, AnomalyDirector.getSecondsUntilCollapse(), stage));
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal("[TEST] Стадия распада мира: " + (stage < 0 ? "auto" : stage)), true);
                            return 1;
                        })))
                .then(Commands.literal("pulse").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    int st = Math.max(2, AnomalyDirector.getDecayStage());
                    AnomalyDirector.applyWorldDecayPulse(player.serverLevel(), player, st);
                    ctx.getSource().sendSuccess(() -> Component.literal("[TEST] Импульс распада мира (стадия " + st + ")"), false);
                    return 1;
                }))
                .then(Commands.literal("structure")
                        .then(Commands.argument("name", StringArgumentType.word()).executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ServerLevel level = player.serverLevel();
                            String name = StringArgumentType.getString(ctx, "name");
                            BlockPos pos = player.blockPosition().relative(player.getDirection(), 10);
                            boolean ok = AlphaStructures.spawnByName(level, name, pos, level.random);
                            ctx.getSource().sendSuccess(() -> Component.literal(ok ? ("[TEST] Структура: " + name) : "pyramid | tree | tunnel | door | hut"), false);
                            return ok ? 1 : 0;
                        })))
                .then(Commands.literal("log")
                        .then(Commands.argument("num", StringArgumentType.word()).executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            int idx;
                            try {
                                idx = Math.max(0, Math.min(7, Integer.parseInt(StringArgumentType.getString(ctx, "num")) - 1));
                            } catch (NumberFormatException e) {
                                ctx.getSource().sendSuccess(() -> Component.literal("[TEST] Используй: /test log <1..8>"), false);
                                return 0;
                            }
                            AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.OPEN_LOG, idx, 0));
                            return 1;
                        })))
                .then(Commands.literal("archive").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.WRITE_ARCHIVE, 0, 0));
                    ctx.getSource().sendSuccess(() -> Component.literal("[TEST] Архив и 4 шифра выгружены в Desktop/AlphaEcho_Logs/archive/"), false);
                    return 1;
                }))
                .then(Commands.literal("ending").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    AnomalyDirector.attemptPurge(player.serverLevel(), player, "7394");
                    return 1;
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    AnomalyDirector.resetAll();
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.DECAY_SYNC, AnomalyDirector.getSecondsUntilCollapse(), 0));
                    ctx.getSource().sendSuccess(() -> Component.literal("[TEST] Состояние мира сброшено в норму."), true);
                    return 1;
                }))
                .then(Commands.literal("status").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    int secs = AnomalyDirector.getSecondsUntilCollapse();
                    String msg = String.format("[TEST] Фаза: %d | Распад: %d/4 | До коллапса: %d:%02d | Очищен: %s",
                            AnomalyDirector.getPhase(level), AnomalyDirector.getDecayStage(), secs / 60, secs % 60, AnomalyDirector.isCachePurged());
                    ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                    return 1;
                }))
                .then(Commands.literal("help").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "/test <fog|sky|blood|glitch|watcher|smile|steps|hum|torch|sign|chat>\n" +
                            "/test decay <auto|0..4> | /test pulse | /test structure <pyramid|tree|tunnel|door|hut>\n" +
                            "/test log <1..8> | /test archive | /test ending | /test status | /test reset"
                    ), false);
                    return 1;
                }));

        event.getDispatcher().register(root);
    }
}
