package dev.alphaecho.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.alphaecho.AlphaEchoConfig;
import dev.alphaecho.AlphaEchoMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.Random;

/**
 * Клиентская атмосфера Alpha-хоррора:
 * - плотный бледно-синий туман раннего Minecraft;
 * - искажение неба/горизонта;
 * - VHS-помехи, туннельное зрение и чёрное моргание;
 * - редкий силуэт и 5-секундный Улыбающийся с белой улыбкой и захватом камеры.
 */
@Mod.EventBusSubscriber(modid = AlphaEchoMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AlphaClientEvents {
    private static final Random RNG = new Random();
    private static final String[] GLITCH_VERSIONS = {
            "Minecraft Alpha v1.0.??_??",
            "PLAYER-04 DETECTED",
            "DON'T LOOK AWAY",
            "CACHE NOT EMPTY",
            "HE IS SMILING",
            "FILE DELETED: FALSE"
    };

    private AlphaClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        AlphaClientState.tick();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        AlphaClientState.reset();
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            AlphaClientState.updateCameraLock();
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (AlphaClientState.smileTicks <= 0) return;
        float progress = 1.0f - (float) AlphaClientState.smileTicks / Math.max(1f, AlphaClientState.smileMaxTicks);
        // Постепенный жуткий наезд камеры на улыбку
        double zoomFactor = 1.0 - (0.28 * progress);
        event.setFOV(event.getFOV() * zoomFactor);
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!AlphaEchoConfig.ENABLE_ALPHA_FOG.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN && event.getMode() != FogRenderer.FogMode.FOG_SKY) return;

        float far = switch (Math.max(AlphaClientState.anomalyPhase, AlphaClientState.decayStage)) {
            case 0 -> 78.0f;
            case 1 -> 64.0f;
            case 2 -> 46.0f;
            case 3 -> 30.0f;
            default -> 16.0f;
        };
        float near = far * 0.25f;

        if (AlphaClientState.smileTicks > 0) {
            far = 28.0f;
            near = 3.0f;
        } else if (AlphaClientState.fogCloseTicks > 0) {
            far = 16.0f;
            near = 2.0f;
        }
        event.setNearPlaneDistance(near);
        event.setFarPlaneDistance(far);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!AlphaEchoConfig.ENABLE_ALPHA_FOG.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        if (AlphaClientState.bloodSkyTicks > 0 || AlphaClientState.decayStage >= 4) {
            event.setRed(0.28f);
            event.setGreen(0.05f);
            event.setBlue(0.06f);
            return;
        }
        if (AlphaClientState.ashSkyTicks > 0 || AlphaClientState.smileTicks > 0 || AlphaClientState.decayStage == 3) {
            event.setRed(0.22f);
            event.setGreen(0.23f);
            event.setBlue(0.26f);
            return;
        }
        long tod = mc.level.getDayTime() % 24000L;
        if (tod < 12500L || tod > 23500L) {
            float dim = Math.max(0.55f, 1.0f - AlphaClientState.anomalyPhase * 0.14f);
            event.setRed(0.72f * dim);
            event.setGreen(0.84f * dim);
            event.setBlue(0.98f * dim);
        }
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();

        // Мгновенное чёрное моргание после исчезновения Улыбающегося
        if (AlphaClientState.blinkTicks > 0) {
            int alpha = Math.min(255, AlphaClientState.blinkTicks * 45);
            g.fill(0, 0, w, h, (alpha << 24));
            return;
        }

        // Олдскульная надпись версии в углу (глючит во время аномалий)
        String versionText = "Minecraft Alpha v1.0.16_02";
        int versionColor = 0xCCFFFFFF;
        if (AlphaClientState.smileTicks > 0 || AlphaClientState.glitchTicks > 0) {
            versionText = GLITCH_VERSIONS[RNG.nextInt(GLITCH_VERSIONS.length)];
            versionColor = AlphaClientState.smileTicks > 0 ? 0xFFFF6666 : 0xFFE6FFE6;
        } else if (AlphaClientState.decayStage >= 3) {
            int s = AlphaClientState.secondsToCollapse;
            versionText = AlphaClientState.decayStage >= 4
                    ? "Alpha v1.0.16_02  [COLLAPSE]"
                    : String.format("Alpha v1.0.16_02  [%d:%02d]", s / 60, s % 60);
            versionColor = 0xFFFF6666;
        } else if (AlphaClientState.bloodSkyTicks > 0) {
            versionText = "Minecraft Alpha v1.0.16_02  [ERR]";
            versionColor = 0xFFFF9999;
        }
        g.drawString(Minecraft.getInstance().font, versionText, 6, 6, versionColor, true);

        // Туннельное затемнение во время 5-секундной фиксации взгляда
        if (AlphaClientState.smileTicks > 0) {
            float p = 1.0f - (float) AlphaClientState.smileTicks / Math.max(1f, AlphaClientState.smileMaxTicks);
            int band = (int) (h * (0.08f + p * 0.14f));
            int a = ((int) (90 + p * 120)) << 24;
            g.fill(0, 0, w, band, a);
            g.fill(0, h - band, w, h, a);
            g.fill(0, band, band, h - band, a);
            g.fill(w - band, band, w, h - band, a);
        }

        if (AlphaClientState.glitchTicks > 0) {
            int bars = 10 + RNG.nextInt(10);
            for (int i = 0; i < bars; i++) {
                int y = RNG.nextInt(Math.max(1, h));
                int bh = 1 + RNG.nextInt(6);
                int shade = RNG.nextBoolean() ? 0x38FFFFFF : 0x50000000;
                g.fill(0, y, w, Math.min(h, y + bh), shade);
            }
            g.fill(0, 0, w, 12, 0x60000000);
            g.fill(0, h - 12, w, h, 0x60000000);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Vec3 cam = event.getCamera().getPosition();

        // Обычный далёкий силуэт
        if (AlphaClientState.watcherTicks > 0 && AlphaClientState.watcherWorldPos != null) {
            renderFigure(event.getPoseStack(), mc, cam, AlphaClientState.watcherWorldPos, false);
        }
        // Полностью чёрный Улыбающийся с белым смайлом
        if (AlphaClientState.smileTicks > 0 && AlphaClientState.smileWorldPos != null) {
            renderFigure(event.getPoseStack(), mc, cam, AlphaClientState.smileWorldPos, true);
        }
    }

    private static void renderFigure(PoseStack ps, Minecraft mc, Vec3 cam, Vec3 wp, boolean smiler) {
        ps.pushPose();
        ps.translate(wp.x - cam.x, wp.y - cam.y, wp.z - cam.z);

        double dx = mc.player.getX() - wp.x;
        double dz = mc.player.getZ() - wp.z;
        float yaw = (float) Math.atan2(dx, dz);
        ps.mulPose(com.mojang.math.Axis.YP.rotation(yaw));

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f mat = ps.last().pose();

        if (!smiler) {
            drawQuad(vc, mat, -0.35f, 0.0f, 0.35f, 2.35f, 0.0f, 5, 5, 8, 245);
            drawQuad(vc, mat, -0.22f, 2.35f, 0.22f, 2.80f, 0.0f, 5, 5, 8, 245);
            drawQuad(vc, mat, -0.14f, 2.54f, -0.06f, 2.60f, 0.01f, 235, 240, 255, 255);
            drawQuad(vc, mat, 0.06f, 2.54f, 0.14f, 2.60f, 0.01f, 235, 240, 255, 255);
        } else {
            // Высокая, худощавая, неестественно вытянутая угольно-чёрная фигура (~3.35 блока)
            drawQuad(vc, mat, -0.22f, 0.0f, -0.05f, 1.18f, 0.0f, 2, 2, 3, 255);  // левая нога (тонкая, с просветом)
            drawQuad(vc, mat,  0.05f, 0.0f,  0.22f, 1.18f, 0.0f, 2, 2, 3, 255);  // правая нога
            drawQuad(vc, mat, -0.25f, 1.18f, 0.25f, 2.50f, 0.0f, 2, 2, 3, 255);  // узкий торс
            drawQuad(vc, mat, -0.37f, 2.24f, 0.37f, 2.52f, 0.0f, 2, 2, 3, 255);  // плечи
            drawQuad(vc, mat, -0.45f, 0.42f, -0.31f, 2.48f, 0.0f, 2, 2, 3, 255); // длинная левая рука
            drawQuad(vc, mat,  0.31f, 0.42f,  0.45f, 2.48f, 0.0f, 2, 2, 3, 255); // длинная правая рука
            drawQuad(vc, mat, -0.10f, 2.48f,  0.10f, 2.60f, 0.0f, 2, 2, 3, 255); // шея
            drawQuad(vc, mat, -0.28f, 2.56f,  0.28f, 3.34f, 0.0f, 2, 2, 3, 255); // вытянутая голова

            // Узкие асимметричные белые глаза с крошечными чёрными точками
            drawQuad(vc, mat, -0.19f, 3.00f, -0.07f, 3.12f, 0.02f, 255, 255, 255, 255);
            drawQuad(vc, mat,  0.06f, 2.98f,  0.19f, 3.09f, 0.02f, 255, 255, 255, 255);
            drawQuad(vc, mat, -0.14f, 3.04f, -0.11f, 3.07f, 0.025f, 2, 2, 3, 255);
            drawQuad(vc, mat,  0.12f, 3.02f,  0.15f, 3.05f, 0.025f, 2, 2, 3, 255);

            // Ультраширокая тонкая белая улыбка от края до края с щелями зубов
            drawQuad(vc, mat, -0.26f, 2.84f, -0.22f, 2.93f, 0.02f, 255, 255, 255, 255);
            drawQuad(vc, mat, -0.23f, 2.76f, -0.18f, 2.86f, 0.02f, 255, 255, 255, 255);
            drawQuad(vc, mat, -0.19f, 2.70f, -0.11f, 2.78f, 0.02f, 255, 255, 255, 255);
            drawQuad(vc, mat, -0.12f, 2.68f,  0.12f, 2.76f, 0.02f, 255, 255, 255, 255);
            drawQuad(vc, mat,  0.11f, 2.70f,  0.19f, 2.78f, 0.02f, 255, 255, 255, 255);
            drawQuad(vc, mat,  0.18f, 2.76f,  0.23f, 2.86f, 0.02f, 255, 255, 255, 255);
            drawQuad(vc, mat,  0.22f, 2.84f,  0.26f, 2.93f, 0.02f, 255, 255, 255, 255);
            // Тёмные вертикальные прорези между зубами
            drawQuad(vc, mat, -0.09f, 2.68f, -0.075f, 2.76f, 0.025f, 2, 2, 3, 255);
            drawQuad(vc, mat, -0.01f, 2.68f,  0.005f, 2.76f, 0.025f, 2, 2, 3, 255);
            drawQuad(vc, mat,  0.07f, 2.68f,  0.085f, 2.76f, 0.025f, 2, 2, 3, 255);
        }

        buffers.endBatch(RenderType.debugQuads());
        ps.popPose();
    }

    private static void drawQuad(VertexConsumer vc, Matrix4f mat, float x0, float y0, float x1, float y1, float z, int r, int g, int b, int a) {
        vc.vertex(mat, x0, y0, z).color(r, g, b, a).endVertex();
        vc.vertex(mat, x1, y0, z).color(r, g, b, a).endVertex();
        vc.vertex(mat, x1, y1, z).color(r, g, b, a).endVertex();
        vc.vertex(mat, x0, y1, z).color(r, g, b, a).endVertex();
    }
}
