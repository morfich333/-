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
 * Команды /alphaecho:
 * - /alphaecho purge <код> доступна ВСЕМ игрокам (финал ARG-расследования);
 * - остальные подкоманды — для оператора (уровень 2) и тестирования.
 */
@Mod.EventBusSubscriber(modid = AlphaEchoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AlphaEchoCommands {
    private AlphaEchoCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("alphaecho")
                        .then(Commands.literal("purge")
                                .then(Commands.argument("code", StringArgumentType.word()).executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String code = StringArgumentType.getString(ctx, "code");
                                    boolean ok = AnomalyDirector.attemptPurge(player.serverLevel(), player, code);
                                    return ok ? 1 : 0;
                                })))
                        .then(Commands.literal("status")
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> {
                                    ServerLevel level = ctx.getSource().getLevel();
                                    int phase = AnomalyDirector.getPhase(level);
                                    long day = level.getDayTime() / 24000L;
                                    String state = AnomalyDirector.isCachePurged() ? "ОЧИЩЕН" : ("Фаза " + phase);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Alpha Echo | День: " + day + " | " + state), false);
                                    return 1;
                                }))
                        .then(Commands.literal("phase")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("value", StringArgumentType.word()).executes(ctx -> {
                                    String val = StringArgumentType.getString(ctx, "value");
                                    int p;
                                    if (val.equalsIgnoreCase("auto")) {
                                        p = -1;
                                    } else {
                                        try {
                                            p = Math.max(0, Math.min(3, Integer.parseInt(val)));
                                        } catch (NumberFormatException e) {
                                            ctx.getSource().sendSuccess(() -> Component.literal("Используй: auto | 0 | 1 | 2 | 3"), false);
                                            return 0;
                                        }
                                    }
                                    AnomalyDirector.setForcedPhase(p);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Фаза установлена: " + (p < 0 ? "auto" : p)), true);
                                    return 1;
                                })))
                        .then(Commands.literal("event")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("name", StringArgumentType.word()).executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String name = StringArgumentType.getString(ctx, "name");
                                    boolean ok = AnomalyDirector.triggerEvent(player.serverLevel(), player, name);
                                    ctx.getSource().sendSuccess(() -> Component.literal(ok ? ("Событие запущено: " + name) : "Неизвестное событие (fog|sky|blood|glitch|watcher|smile|steps|hum|torch|sign|chat|random)"), false);
                                    return ok ? 1 : 0;
                                })))
                        .then(Commands.literal("log")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("num", StringArgumentType.word()).executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int idx;
                                    try {
                                        idx = Math.max(0, Math.min(7, Integer.parseInt(StringArgumentType.getString(ctx, "num")) - 1));
                                    } catch (NumberFormatException e) {
                                        ctx.getSource().sendSuccess(() -> Component.literal("Используй: /alphaecho log 1..8"), false);
                                        return 0;
                                    }
                                    AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.OPEN_LOG, idx, 0));
                                    return 1;
                                })))
                        .then(Commands.literal("archive")
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.WRITE_ARCHIVE, 0, 0));
                                    return 1;
                                }))
                        .then(Commands.literal("structure")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("name", StringArgumentType.word()).executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ServerLevel level = player.serverLevel();
                                    String name = StringArgumentType.getString(ctx, "name");
                                    BlockPos pos = player.blockPosition().relative(player.getDirection(), 10);
                                    boolean ok = AlphaStructures.spawnByName(level, name, pos, level.random);
                                    ctx.getSource().sendSuccess(() -> Component.literal(ok ? ("Структура создана: " + name + " @ " + pos.toShortString()) : "Неизвестная структура (pyramid|tree|tunnel|door|hut)"), true);
                                    return ok ? 1 : 0;
                                })))
        );
    }
}
