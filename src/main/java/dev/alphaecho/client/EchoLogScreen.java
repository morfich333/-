package dev.alphaecho.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Старый терминальный экран чтения кассет echo_log в стиле Alpha 1.0.16_02.
 */
public class EchoLogScreen extends Screen {
    private static final int BOX_W = 396;
    private static final int BOX_H = 236;
    private final int logIndex;

    public EchoLogScreen(int logIndex) {
        super(Component.literal("Alpha 1.0.16_02"));
        this.logIndex = logIndex;
    }

    @Override
    protected void init() {
        DesktopLogWriter.writeLogOnce(logIndex, true);
        if (logIndex >= 1) DesktopLogWriter.writeArchiveForPhase(1, false);
        if (logIndex >= 2) DesktopLogWriter.writeArchiveForPhase(2, false);
        if (logIndex >= 3) DesktopLogWriter.writeArchiveForPhase(3, false);
        if (logIndex >= 5) DesktopLogWriter.writeFinalCipher(true);

        int bw = Math.min(BOX_W, width - 16);
        int bh = Math.min(BOX_H, height - 16);
        int left = (width - bw) / 2;
        int top = (height - bh) / 2;
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
                .bounds(left + bw - 82, top + bh - 26, 70, 18)
                .build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xBC000000);
        int bw = Math.min(BOX_W, width - 16);
        int bh = Math.min(BOX_H, height - 16);
        int left = (width - bw) / 2;
        int top = (height - bh) / 2;

        g.fill(left - 2, top - 2, left + bw + 2, top + bh + 2, 0xFF4A4E4A);
        g.fill(left, top, left + bw, top + bh, 0xFF090C09);
        g.fill(left, top, left + bw, top + 24, 0xFF151C15);

        DesktopLogWriter.LogEntry entry = DesktopLogWriter.getEntry(logIndex);
        g.drawString(font, entry.title(), left + 10, top + 8, 0xFFC2E8A4, false);

        int y = top + 34;
        for (String line : entry.lines()) {
            if (y > top + bh - 36) break;
            g.drawString(font, line, left + 12, y, 0xFFD6DDD2, false);
            y += 12;
        }

        g.drawString(font, "Desktop/AlphaEcho_Logs/" + entry.fileName(), left + 12, top + bh - 20, 0xFF7D8A7D, false);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
