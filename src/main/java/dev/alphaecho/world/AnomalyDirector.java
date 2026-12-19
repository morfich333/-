package dev.alphaecho.world;

import dev.alphaecho.AlphaEchoConfig;
import dev.alphaecho.AlphaEchoMod;
import dev.alphaecho.item.EchoLogItem;
import dev.alphaecho.network.AlphaNetwork;
import dev.alphaecho.network.EchoPacket;
import dev.alphaecho.registry.ModBlocks;
import dev.alphaecho.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Режиссёр психологического хоррора и реального распада мира (Stage 0..4),
 * если игрок не успеет расшифровать 4 файла и ввести /alphaecho purge <код>.
 */
@Mod.EventBusSubscriber(modid = AlphaEchoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AnomalyDirector {
    private static final Map<UUID, Integer> NEXT_EVENT_TICKS = new HashMap<>();
    private static final Map<UUID, Integer> NEXT_STRUCTURE_TICKS = new HashMap<>();
    private static final Map<UUID, Integer> ACTIVE_SMILE_TICKS = new HashMap<>();
    private static final Map<UUID, BlockPos> ACTIVE_SMILE_POS = new HashMap<>();
    private static final Map<UUID, Integer> SMILE_ENCOUNTERS = new HashMap<>();

    private static final String PURGE_CODE = "7394";
    private static boolean cachePurged = false;
    private static int forcedPhase = -1; // -1 = авто по игровому дню
    private static int forcedDecayStage = -1; // -1 = авто по времени
    private static int decayTicksElapsed = 0;
    private static int lastAnnouncedStage = 0;

    private static final String[] GHOST_MESSAGES = {
            "<...> не смотри туда",
            "chunk -12, 04: empty",
            "выход не загружен",
            "кто оставил факел?",
            "Alpha 1.0.16_02 ... signal lost",
            "слышишь?"
    };

    private AnomalyDirector() {}

    public static void setForcedPhase(int phase) {
        forcedPhase = phase;
        if (phase >= 0) cachePurged = false;
    }

    public static void setForcedDecayStage(int stage) {
        forcedDecayStage = stage;
        if (stage >= 0) cachePurged = false;
    }

    public static void resetAll() {
        cachePurged = false;
        forcedPhase = -1;
        forcedDecayStage = -1;
        decayTicksElapsed = 0;
        lastAnnouncedStage = 0;
        ACTIVE_SMILE_TICKS.clear();
        ACTIVE_SMILE_POS.clear();
        NEXT_EVENT_TICKS.clear();
    }

    public static boolean isCachePurged() {
        return cachePurged;
    }

    public static int getPhase(ServerLevel level) {
        if (cachePurged) return 0;
        if (forcedPhase >= 0 && forcedPhase <= 3) return forcedPhase;
        long day = level.getDayTime() / 24000L;
        if (day >= 4) return 3;
        if (day >= 2) return 2;
        if (day >= 1) return 1;
        return 0;
    }

    public static int getCollapseTotalTicks() {
        return Math.max(2 * 60 * 20, AlphaEchoConfig.DECAY_MINUTES_TO_COLLAPSE.get() * 60 * 20);
    }

    public static int getDecayStage() {
        if (cachePurged) return 0;
        if (forcedDecayStage >= 0 && forcedDecayStage <= 4) return forcedDecayStage;
        if (!AlphaEchoConfig.ENABLE_WORLD_DECAY.get()) return 0;
        double frac = (double) decayTicksElapsed / (double) getCollapseTotalTicks();
        if (frac >= 1.0) return 4;
        if (frac >= 0.72) return 3;
        if (frac >= 0.46) return 2;
        if (frac >= 0.24) return 1;
        return 0;
    }

    public static int getSecondsUntilCollapse() {
        if (cachePurged) return 0;
        if (forcedDecayStage == 4) return 0;
        int remTicks = Math.max(0, getCollapseTotalTicks() - decayTicksElapsed);
        return remTicks / 20;
    }

    public static boolean attemptPurge(ServerLevel level, ServerPlayer player, String code) {
        if (PURGE_CODE.equals(code.trim())) {
            cachePurged = true;
            forcedPhase = 0;
            forcedDecayStage = 0;
            ACTIVE_SMILE_TICKS.remove(player.getUUID());
            ACTIVE_SMILE_POS.remove(player.getUUID());
            player.heal(player.getMaxHealth());
            AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.PURGE_ENDING, 0, 0));
            player.sendSystemMessage(Component.literal("[Alpha 1.0.16_02] Кэш очищен. Распад мира остановлен. Проверь FINAL_MESSAGE.log на рабочем столе.")
                    .withStyle(ChatFormatting.GREEN));
            level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8f, 1.0f);
            return true;
        }
        player.sendSystemMessage(Component.literal("[ERR] Неверный код. Он услышал.")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        triggerSmileStare(level, player, Math.max(2, getPhase(level)), level.random);
        return false;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            if (level.dimension() != ServerLevel.OVERWORLD) continue;
            if (level.players().isEmpty()) continue;

            if (!cachePurged && AlphaEchoConfig.ENABLE_WORLD_DECAY.get() && forcedDecayStage < 0) {
                decayTicksElapsed++;
            }

            int phase = getPhase(level);
            int decayStage = getDecayStage();
            int secsLeft = getSecondsUntilCollapse();

            // Уведомления при переходе на новую стадию разрушения мира
            if (decayStage > lastAnnouncedStage && !cachePurged) {
                lastAnnouncedStage = decayStage;
                String warn = switch (decayStage) {
                    case 1 -> "[WARN] Обнаружена утечка кэша. Почва начинает искажаться.";
                    case 2 -> "[WARN] Повреждение чанков! Листва исчезает, земля проваливается.";
                    case 3 -> "[CRITICAL] Распад кэша ускоряется! Проверь EMERGENCY_LOG.txt на рабочем столе.";
                    default -> "[FATAL] КОЛЛАПС КЭША! Мир разрушается. Введи /alphaecho purge <код>!";
                };
                ChatFormatting fmt = decayStage >= 3 ? ChatFormatting.RED : ChatFormatting.GOLD;
                for (ServerPlayer p : level.players()) {
                    p.sendSystemMessage(Component.literal(warn).withStyle(fmt, ChatFormatting.BOLD));
                    AlphaNetwork.send(p, new EchoPacket(EchoPacket.Kind.DECAY_SYNC, secsLeft, decayStage));
                }
            }

            for (ServerPlayer player : level.players()) {
                UUID id = player.getUUID();
                if (player.tickCount % 80 == 0) {
                    AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.PHASE_SYNC, 0, phase));
                    AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.DECAY_SYNC, secsLeft, decayStage));
                }

                // Периодическое реальное разрушение/порча ландшафта вокруг игрока
                if (!cachePurged && decayStage >= 1) {
                    int pulseEvery = switch (decayStage) {
                        case 1 -> 200; // раз в 10с
                        case 2 -> 100; // раз в 5с
                        case 3 -> 45;  // раз в ~2.2с
                        default -> 22; // раз в ~1.1с
                    };
                    if (player.tickCount % pulseEvery == 0) {
                        applyWorldDecayPulse(level, player, decayStage);
                    }
                }

                // Активное 5-секундное событие "Улыбающийся": перемешиваем инвентарь 3 раза без потери предметов
                Integer smileLeft = ACTIVE_SMILE_TICKS.get(id);
                if (smileLeft != null) {
                    if (smileLeft == 100 || smileLeft == 64 || smileLeft == 30) {
                        shuffleInventorySafely(player, level.random);
                    }
                    if (smileLeft == 1) {
                        ACTIVE_SMILE_TICKS.remove(id);
                        BlockPos vanishPos = ACTIVE_SMILE_POS.remove(id);
                        if (vanishPos != null && phase >= 2 && level.isLoaded(vanishPos) && level.isEmptyBlock(vanishPos)) {
                            level.setBlockAndUpdate(vanishPos, ModBlocks.STATIC_BLOCK.get().defaultBlockState());
                        }
                        maybeSlipEchoTape(player, level.random, phase);
                    } else {
                        ACTIVE_SMILE_TICKS.put(id, smileLeft - 1);
                    }
                }

                // Редкие события (на стадии 3-4 участиваются)
                if (!cachePurged && AlphaEchoConfig.ENABLE_EVENTS.get() && !ACTIVE_SMILE_TICKS.containsKey(id)) {
                    int remaining = NEXT_EVENT_TICKS.getOrDefault(id, randomEventTicks(level.random, phase, decayStage)) - 1;
                    if (remaining <= 0) {
                        triggerEvent(level, player, "random");
                        remaining = randomEventTicks(level.random, phase, decayStage);
                    }
                    NEXT_EVENT_TICKS.put(id, remaining);
                }

                // Редкая генерация лиминальных альфа-структур рядом с игроком
                if (!cachePurged && AlphaEchoConfig.ENABLE_STRUCTURES.get()) {
                    int sRem = NEXT_STRUCTURE_TICKS.getOrDefault(id, 600) - 1;
                    if (sRem <= 0) {
                        sRem = 600 + level.random.nextInt(400);
                        int chance = Math.max(1, AlphaEchoConfig.STRUCTURE_CHANCE_ONE_IN.get());
                        if (level.random.nextInt(chance) == 0) {
                            BlockPos pos = AlphaStructures.findSurfaceNear(level, player.blockPosition(), 34, 62, level.random);
                            if (pos != null) {
                                AlphaStructures.spawnRandom(level, pos, level.random);
                            }
                        }
                    }
                    NEXT_STRUCTURE_TICKS.put(id, sRem);
                }
            }
        }
    }

    /**
     * Безопасная порча/разрушение природы вокруг игрока.
     * Сундуки, кровати, двери и верстаки НИКОГДА не удаляются, чтобы игрок всегда мог завершить расследование!
     */
    public static void applyWorldDecayPulse(ServerLevel level, ServerPlayer player, int stage) {
        RandomSource rand = level.random;
        int effectiveStage = Math.max(1, Math.min(4, stage));
        int count = switch (effectiveStage) {
            case 1 -> 2;
            case 2 -> 4;
            case 3 -> 7;
            default -> 12;
        };

        BlockPos center = player.blockPosition();
        for (int i = 0; i < count; i++) {
            int dx = rand.nextInt(37) - 18;
            int dz = rand.nextInt(37) - 18;
            // Держим непосредственную точку под ногами (радиус 3) целой
            if (dx * dx + dz * dz < 9) continue;

            int x = center.getX() + dx;
            int z = center.getZ() + dz;
            BlockPos probe = new BlockPos(x, center.getY(), z);
            if (!level.isLoaded(probe)) continue;

            int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
            if (topY <= level.getMinBuildHeight() + 4) continue;
            BlockPos target = new BlockPos(x, topY, z);
            BlockState s = level.getBlockState(target);
            if (!isSafeToCorrupt(s)) continue;

            if (effectiveStage == 1) {
                if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.STONE)) {
                    level.setBlockAndUpdate(target, ModBlocks.CORRUPTED_STONE.get().defaultBlockState());
                } else if (s.is(BlockTags.LEAVES)) {
                    level.removeBlock(target, false);
                }
            } else if (effectiveStage == 2) {
                if (s.is(BlockTags.LEAVES)) {
                    level.removeBlock(target, false);
                } else if (rand.nextInt(4) == 0) {
                    level.setBlockAndUpdate(target, ModBlocks.STATIC_BLOCK.get().defaultBlockState());
                } else if (rand.nextInt(5) == 0) {
                    level.removeBlock(target, false); // мелкая дыра в рельефе
                } else {
                    level.setBlockAndUpdate(target, ModBlocks.CORRUPTED_STONE.get().defaultBlockState());
                }
            } else if (effectiveStage == 3) {
                if (rand.nextInt(4) == 0) {
                    carveMiniFracture(level, target, 2, rand);
                } else if (rand.nextInt(3) == 0) {
                    level.setBlockAndUpdate(target, ModBlocks.STATIC_BLOCK.get().defaultBlockState());
                } else {
                    level.setBlockAndUpdate(target, ModBlocks.CORRUPTED_STONE.get().defaultBlockState());
                }
            } else {
                // Stage 4: активный коллапс земли!
                if (rand.nextInt(2) == 0) {
                    carveMiniFracture(level, target, 4 + rand.nextInt(4), rand);
                } else {
                    level.setBlockAndUpdate(target, rand.nextBoolean()
                            ? ModBlocks.STATIC_BLOCK.get().defaultBlockState()
                            : ModBlocks.CORRUPTED_STONE.get().defaultBlockState());
                }
            }
        }

        // Редкий грохот, тряска экрана и короткая вспышка тьмы на стадиях 3-4
        if (effectiveStage >= 3 && rand.nextInt(effectiveStage == 4 ? 2 : 4) == 0) {
            AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.COLLAPSE_PULSE, effectiveStage == 4 ? 26 : 16, effectiveStage));
            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.AMBIENT, 0.55f, 0.45f + rand.nextFloat() * 0.2f);
            if (effectiveStage == 4) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 22, 0, false, false, false));
            }
            extinguishNearbyTorch(level, player);
        }
    }

    private static void carveMiniFracture(ServerLevel level, BlockPos top, int depth, RandomSource rand) {
        int r = rand.nextBoolean() ? 1 : 0;
        for (int ox = -r; ox <= r; ox++) {
            for (int oz = -r; oz <= r; oz++) {
                for (int dy = 0; dy < depth; dy++) {
                    BlockPos bp = top.offset(ox, -dy, oz);
                    if (bp.getY() <= level.getMinBuildHeight() + 3) continue;
                    BlockState bs = level.getBlockState(bp);
                    if (isSafeToCorrupt(bs)) {
                        level.setBlockAndUpdate(bp, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    private static boolean isSafeToCorrupt(BlockState s) {
        if (s.isAir() || s.is(Blocks.BEDROCK) || s.is(ModBlocks.STATIC_BLOCK.get())) return false;
        if (s.getBlock() instanceof BaseEntityBlock) return false; // сундуки, печки, таблички в безопасности
        if (s.getBlock() instanceof BedBlock || s.getBlock() instanceof DoorBlock) return false;
        if (s.is(Blocks.CRAFTING_TABLE) || s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH)) return false;
        return s.getFluidState().isEmpty();
    }

    private static int randomEventTicks(RandomSource rand, int phase, int decayStage) {
        int minS = AlphaEchoConfig.MIN_EVENT_INTERVAL_SECONDS.get();
        int maxS = Math.max(minS + 5, AlphaEchoConfig.MAX_EVENT_INTERVAL_SECONDS.get());
        double scale = switch (Math.max(phase, decayStage)) {
            case 0 -> 1.35;
            case 1 -> 1.00;
            case 2 -> 0.78;
            case 3 -> 0.55;
            default -> 0.35;
        };
        int sec = (int) ((minS + rand.nextInt(maxS - minS + 1)) * scale);
        return Math.max(12 * 20, sec * 20);
    }

    public static boolean triggerEvent(ServerLevel level, ServerPlayer player, String name) {
        int phase = Math.max(getPhase(level), Math.min(3, getDecayStage()));
        RandomSource rand = level.random;
        String key = name.toLowerCase();
        if (key.equals("random")) {
            int roll = rand.nextInt(phase >= 2 ? 12 : (phase >= 1 ? 8 : 7));
            key = switch (roll) {
                case 0 -> "fog";
                case 1 -> "steps";
                case 2 -> "hum";
                case 3 -> "sky";
                case 4 -> "torch";
                case 5 -> "sign";
                case 6 -> "watcher";
                case 7 -> "smile";
                case 8 -> "blood";
                case 9 -> "glitch";
                case 10 -> "smile";
                default -> "chat";
            };
        }

        switch (key) {
            case "fog" -> AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.FOG_CLOSE, 320 + rand.nextInt(220), phase));
            case "sky" -> AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.ASH_SKY, 260 + rand.nextInt(180), phase));
            case "blood" -> AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.BLOOD_HORIZON, 240 + rand.nextInt(160), phase));
            case "glitch" -> AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.STATIC_GLITCH, 18 + rand.nextInt(16), phase));
            case "watcher" -> AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.WATCHER_SILHOUETTE, 30 + rand.nextInt(30), phase));
            case "smile" -> triggerSmileStare(level, player, phase, rand);
            case "steps" -> AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.PHANTOM_STEPS, 60, phase));
            case "hum" -> AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.DISTANT_HUM, 120, phase));
            case "torch" -> extinguishNearbyTorch(level, player);
            case "sign" -> placeSignBehindPlayer(level, player, rand);
            case "chat" -> player.sendSystemMessage(Component.literal(GHOST_MESSAGES[rand.nextInt(GHOST_MESSAGES.length)])
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void triggerSmileStare(ServerLevel level, ServerPlayer player, int phase, RandomSource rand) {
        Vec3 look = player.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 0.01) look = new Vec3(0, 0, 1);
        look = look.normalize();

        double baseDist = switch (phase) {
            case 0 -> 23.0;
            case 1 -> 20.0;
            case 2 -> 17.0;
            default -> 14.0;
        };
        double dist = baseDist + rand.nextDouble() * 3.0;
        double sx = player.getX() + look.x * dist;
        double sz = player.getZ() + look.z * dist;
        double sy = player.getY();
        BlockPos probe = BlockPos.containing(sx, sy, sz);
        if (level.isLoaded(probe)) {
            int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, probe.getX(), probe.getZ());
            if (Math.abs(groundY - player.getY()) <= 8.0) {
                sy = groundY;
            }
        }

        int durationTicks = 100;
        ACTIVE_SMILE_TICKS.put(player.getUUID(), durationTicks);
        ACTIVE_SMILE_POS.put(player.getUUID(), BlockPos.containing(sx, sy, sz));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 3, false, false, false));
        AlphaNetwork.send(player, new EchoPacket(EchoPacket.Kind.SMILE_STARE, durationTicks, phase, sx, sy, sz));
        extinguishNearbyTorch(level, player);
    }

    private static void shuffleInventorySafely(ServerPlayer player, RandomSource rand) {
        int size = 36;
        ItemStack[] copy = new ItemStack[size];
        for (int i = 0; i < size; i++) {
            copy[i] = player.getInventory().getItem(i).copy();
        }
        for (int i = size - 1; i > 0; i--) {
            int j = rand.nextInt(i + 1);
            ItemStack tmp = copy[i];
            copy[i] = copy[j];
            copy[j] = tmp;
        }
        for (int i = 0; i < size; i++) {
            player.getInventory().setItem(i, copy[i]);
        }
        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.35f, 0.45f + rand.nextFloat() * 0.2f);
    }

    private static void maybeSlipEchoTape(ServerPlayer player, RandomSource rand, int phase) {
        int seen = SMILE_ENCOUNTERS.merge(player.getUUID(), 1, Integer::sum);
        if (rand.nextInt(2) != 0 && seen < 2) return;
        int logIdx = Math.min(7, 3 + Math.min(4, Math.max(phase >= 2 ? seen : 0, phase >= 3 ? 4 : 0)));
        ItemStack tape = EchoLogItem.withIndex(ModItems.ECHO_LOG.get(), logIdx);
        for (int i = 0; i < 36; i++) {
            ItemStack existing = player.getInventory().getItem(i);
            if (existing.is(ModItems.ECHO_LOG.get()) && existing.hasTag() && existing.getTag().getInt(EchoLogItem.KEY_LOG_INDEX) == logIdx) {
                return;
            }
        }
        for (int i = 0; i < 36; i++) {
            if (player.getInventory().getItem(i).isEmpty()) {
                player.getInventory().setItem(i, tape);
                player.inventoryMenu.broadcastChanges();
                player.sendSystemMessage(Component.literal("...").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
                return;
            }
        }
    }

    private static void extinguishNearbyTorch(ServerLevel level, ServerPlayer player) {
        BlockPos p = player.blockPosition();
        for (BlockPos check : BlockPos.betweenClosed(p.offset(-10, -4, -10), p.offset(10, 4, 10))) {
            BlockState s = level.getBlockState(check);
            if (s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH)) {
                level.removeBlock(check, false);
                level.playSound(null, check, SoundEvents.FIRE_EXTINGUISH, SoundSource.AMBIENT, 0.7f, 0.7f);
                return;
            }
        }
    }

    private static void placeSignBehindPlayer(ServerLevel level, ServerPlayer player, RandomSource rand) {
        Vec3 back = player.getLookAngle().multiply(-1, 0, -1).normalize();
        BlockPos target = BlockPos.containing(player.getX() + back.x * 6, player.getY(), player.getZ() + back.z * 6);
        int rot = ((int) Math.round(player.getYRot() / 22.5f)) & 15;
        AlphaStructures.placeCrypticSign(level, target, rand, rot);
    }
}
