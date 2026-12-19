package dev.alphaecho.client;

import dev.alphaecho.network.EchoPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Хранит активные клиентские эффекты искажения: туман, цвет неба, VHS-глитч,
 * шаги, далёкий гул, силуэт и 5-секундную фиксацию камеры на Улыбающемся.
 */
public final class AlphaClientState {
    public static int anomalyPhase = 0;
    public static int decayStage = 0;
    public static int secondsToCollapse = 0;
    public static int collapseShakeTicks = 0;
    public static int fogCloseTicks = 0;
    public static int ashSkyTicks = 0;
    public static int bloodSkyTicks = 0;
    public static int glitchTicks = 0;
    public static int watcherTicks = 0;
    public static int smileTicks = 0;
    public static int smileMaxTicks = 100;
    public static int blinkTicks = 0;
    public static int pendingStepsTicks = 0;
    public static Vec3 watcherWorldPos = null;
    public static Vec3 smileWorldPos = null;

    private AlphaClientState() {}

    public static void applyPacket(EchoPacket pkt) {
        Minecraft mc = Minecraft.getInstance();
        anomalyPhase = pkt.phase();
        switch (pkt.kind()) {
            case FOG_CLOSE -> fogCloseTicks = Math.max(fogCloseTicks, pkt.durationTicks());
            case ASH_SKY -> ashSkyTicks = Math.max(ashSkyTicks, pkt.durationTicks());
            case BLOOD_HORIZON -> {
                bloodSkyTicks = Math.max(bloodSkyTicks, pkt.durationTicks());
                glitchTicks = Math.max(glitchTicks, 12);
            }
            case STATIC_GLITCH -> {
                glitchTicks = Math.max(glitchTicks, pkt.durationTicks());
                if (mc.level != null && mc.player != null) {
                    mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                            SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 0.45f, 0.5f, false);
                }
            }
            case WATCHER_SILHOUETTE -> {
                if (mc.player != null) {
                    Vec3 look = mc.player.getLookAngle().multiply(1, 0, 1).normalize();
                    if (look.lengthSqr() < 0.01) look = new Vec3(0, 0, 1);
                    watcherWorldPos = new Vec3(
                            mc.player.getX() + look.x * 21.0,
                            mc.player.getY(),
                            mc.player.getZ() + look.z * 21.0
                    );
                    watcherTicks = Math.max(watcherTicks, pkt.durationTicks());
                    fogCloseTicks = Math.max(fogCloseTicks, 140);
                }
            }
            case SMILE_STARE -> {
                smileWorldPos = new Vec3(pkt.x(), pkt.y(), pkt.z());
                smileMaxTicks = Math.max(20, pkt.durationTicks());
                smileTicks = smileMaxTicks;
                fogCloseTicks = Math.max(fogCloseTicks, smileMaxTicks + 60);
                ashSkyTicks = Math.max(ashSkyTicks, smileMaxTicks + 40);
                glitchTicks = Math.max(glitchTicks, 8);
                if (mc.level != null && mc.player != null) {
                    mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                            SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 1.0f, 0.35f, false);
                }
            }
            case PHANTOM_STEPS -> pendingStepsTicks = Math.max(pendingStepsTicks, 60);
            case DISTANT_HUM -> {
                if (mc.level != null && mc.player != null) {
                    mc.level.playLocalSound(
                            mc.player.getX() + 14.0,
                            mc.player.getY() - 2.0,
                            mc.player.getZ() - 10.0,
                            SoundEvents.AMBIENT_CAVE.value(),
                            SoundSource.AMBIENT,
                            0.9f,
                            0.42f,
                            false
                    );
                }
            }
            case PHASE_SYNC -> {
                if (mc.player != null) {
                    int p = Math.min(3, Math.max(0, pkt.phase()));
                    DesktopLogWriter.writeReadmeAndBase(p == 0);
                    DesktopLogWriter.writeLogOnce(p, p >= 1);
                    DesktopLogWriter.writeArchiveForPhase(p, p >= 1);
                }
            }
            case OPEN_LOG -> mc.setScreen(new EchoLogScreen(pkt.durationTicks()));
            case WRITE_LOG -> DesktopLogWriter.writeLogOnce(pkt.durationTicks(), true);
            case WRITE_ARCHIVE -> DesktopLogWriter.writeAllArchive();
            case PURGE_ENDING -> {
                reset();
                anomalyPhase = 0;
                decayStage = 0;
                glitchTicks = 16;
                DesktopLogWriter.writeFinalEnding();
            }
            case DECAY_SYNC -> {
                decayStage = pkt.phase();
                secondsToCollapse = pkt.durationTicks();
                if (decayStage >= 3) {
                    DesktopLogWriter.writeEmergencyLog();
                }
            }
            case COLLAPSE_PULSE -> {
                collapseShakeTicks = Math.max(collapseShakeTicks, pkt.durationTicks());
                glitchTicks = Math.max(glitchTicks, 14);
                fogCloseTicks = Math.max(fogCloseTicks, 80);
            }
        }
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (fogCloseTicks > 0) fogCloseTicks--;
        if (ashSkyTicks > 0) ashSkyTicks--;
        if (bloodSkyTicks > 0) bloodSkyTicks--;
        if (glitchTicks > 0) glitchTicks--;
        if (blinkTicks > 0) blinkTicks--;
        if (collapseShakeTicks > 0) collapseShakeTicks--;

        if (watcherTicks > 0) {
            watcherTicks--;
            if (mc.player != null && watcherWorldPos != null && mc.player.position().distanceToSqr(watcherWorldPos) < 11.0 * 11.0) {
                watcherTicks = 0;
                glitchTicks = 10;
            }
        }

        if (smileTicks > 0) {
            smileTicks--;
            if (mc.level != null && mc.player != null && smileWorldPos != null) {
                // Жуткое сердцебиение каждые ~0.9с и всплеск помех в момент тасовки инвентаря
                if (smileTicks % 18 == 0) {
                    mc.level.playLocalSound(
                            mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                            SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 0.85f, 0.82f, false
                    );
                }
                if (smileTicks == 99 || smileTicks == 64 || smileTicks == 30) {
                    glitchTicks = Math.max(glitchTicks, 9);
                }
            }
            if (smileTicks == 0) {
                // Короткое чёрное "моргание", после которого силуэт бесследно исчезает
                blinkTicks = 8;
                glitchTicks = Math.max(glitchTicks, 10);
                smileWorldPos = null;
                if (anomalyPhase >= 2) {
                    DesktopLogWriter.writeLogOnce(4, false);
                    DesktopLogWriter.writeLogOnce(5, false);
                    DesktopLogWriter.writeLogOnce(6, true);
                    DesktopLogWriter.writeLogOnce(7, false);
                    DesktopLogWriter.writeFinalCipher(true);
                } else {
                    DesktopLogWriter.writeLogOnce(3, true);
                    DesktopLogWriter.writeArchiveForPhase(Math.max(1, anomalyPhase), true);
                }
            }
        }

        if (pendingStepsTicks > 0) {
            pendingStepsTicks--;
            if (mc.level != null && mc.player != null && pendingStepsTicks % 14 == 0) {
                Vec3 back = mc.player.getLookAngle().multiply(-1, 0, -1).normalize();
                if (back.lengthSqr() < 0.01) back = new Vec3(0, 0, -1);
                double dist = 2.6 + (pendingStepsTicks / 14.0) * 1.1;
                mc.level.playLocalSound(
                        mc.player.getX() + back.x * dist,
                        mc.player.getY(),
                        mc.player.getZ() + back.z * dist,
                        SoundEvents.GRASS_STEP,
                        SoundSource.AMBIENT,
                        0.42f,
                        0.85f + (mc.level.random.nextFloat() * 0.15f),
                        false
                );
            }
        }
    }

    /**
     * Вызывается каждый кадр, чтобы камера плавно и неотвратимо фиксировалась на улыбающемся лице.
     */
    public static void updateCameraLock() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // Короткая дрожь камеры во время обвалов и импульсов распада мира
        if (smileTicks <= 0 && collapseShakeTicks > 0 && mc.level != null) {
            float amp = 0.55f + (decayStage >= 4 ? 0.55f : 0.25f);
            float dy = (mc.level.random.nextFloat() - 0.5f) * amp;
            float dp = (mc.level.random.nextFloat() - 0.5f) * amp;
            mc.player.setYRot(mc.player.getYRot() + dy);
            mc.player.setXRot(Mth.clamp(mc.player.getXRot() + dp, -89.0f, 89.0f));
            return;
        }

        if (smileTicks <= 0 || smileWorldPos == null) return;

        Vec3 eye = mc.player.getEyePosition(1.0f);
        // Целимся прямо в уровень белой улыбки на голове фигуры
        double tx = smileWorldPos.x - eye.x;
        double ty = (smileWorldPos.y + 2.86) - eye.y;
        double tz = smileWorldPos.z - eye.z;
        double horiz = Math.sqrt(tx * tx + tz * tz);

        float targetYaw = (float) (Mth.atan2(tz, tx) * (180.0 / Math.PI)) - 90.0f;
        float targetPitch = (float) -(Mth.atan2(ty, Math.max(0.001, horiz)) * (180.0 / Math.PI));

        float curYaw = mc.player.getYRot();
        float curPitch = mc.player.getXRot();
        float yawDiff = Mth.wrapDegrees(targetYaw - curYaw);
        float pitchDiff = targetPitch - curPitch;

        float intensity = 1.0f - (float) smileTicks / Math.max(1f, smileMaxTicks);
        float pull = 0.24f + intensity * 0.42f;
        float jitter = (mc.level != null ? (mc.level.random.nextFloat() - 0.5f) : 0f) * (0.25f + intensity * 0.9f);

        float nextYaw = curYaw + yawDiff * pull + jitter;
        float nextPitch = Mth.clamp(curPitch + pitchDiff * pull + jitter * 0.6f, -89.0f, 89.0f);

        mc.player.setYRot(nextYaw);
        mc.player.yRotO = nextYaw;
        mc.player.setXRot(nextPitch);
        mc.player.xRotO = nextPitch;
    }

    public static void reset() {
        fogCloseTicks = 0;
        ashSkyTicks = 0;
        bloodSkyTicks = 0;
        glitchTicks = 0;
        watcherTicks = 0;
        smileTicks = 0;
        blinkTicks = 0;
        collapseShakeTicks = 0;
        decayStage = 0;
        secondsToCollapse = 0;
        pendingStepsTicks = 0;
        watcherWorldPos = null;
        smileWorldPos = null;
    }
}
