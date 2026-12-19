package dev.mibson.ultiminer.client;

import dev.mibson.ultiminer.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/** Desenha as informações do Ultiminer no HUD (painel ou texto perto da mira). */
public final class HudRenderer {
    private static final FontDescription UNIFORM =
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("minecraft", "uniform"));

    private HudRenderer() {}

    /** Chamado pelo gancho de HUD de cada loader. */
    public static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !UltimineClient.hudActive) return;
        draw(g, mc, ClientConfig.lastMode, UltimineClient.hudCount, UltimineClient.hudNoServer,
                UltimineClient.hudHarvest ? "ultiminer.mode.harvest" : ClientConfig.lastMode.translationKey);
    }

    /** Desenha com dados de exemplo (pré-visualização no gerenciador). */
    public static void draw(GuiGraphicsExtractor g, Minecraft mc, Mode mode, int count, boolean noServer) {
        draw(g, mc, mode, count, noServer, mode.translationKey);
    }

    public static void draw(GuiGraphicsExtractor g, Minecraft mc, Mode mode, int count, boolean noServer, String label) {
        switch (ClientConfig.infoStyle) {
            case PANEL -> drawPanel(g, mc, mode, count, noServer, label);
            case CROSSHAIR -> drawCrosshair(g, mc, count, noServer, label);
            default -> { }
        }
    }

    public static MutableComponent styled(Component c) {
        MutableComponent m = c.copy();
        if (ClientConfig.infoFont == ClientConfig.InfoFont.UNIFORM) {
            m = m.withStyle(s -> s.withFont(UNIFORM));
        }
        return m;
    }

    public static int accent(float offset) {
        float t = System.currentTimeMillis() / 50f * ClientConfig.animationSpeed / 100f;
        return Colors.outline(ClientConfig.outlineStyle == ClientConfig.OutlineStyle.STATIC
                        ? ClientConfig.OutlineStyle.STATIC : ClientConfig.outlineStyle,
                Colors.setAlpha(ClientConfig.outlineColor, 255), Colors.setAlpha(ClientConfig.outlineColorAlt, 255),
                offset, t);
    }

    private static void drawPanel(GuiGraphicsExtractor g, Minecraft mc, Mode mode, int count, boolean noServer, String label) {
        Font font = mc.font;
        Component title = styled(Component.literal("ULTIMINER"));
        Component line1 = noServer
                ? styled(Component.translatable("ultiminer.hud.no_server"))
                : styled(Component.translatable(label));
        Component line2 = styled(Component.translatable("ultiminer.hud.blocks", count));

        int pad = 6;
        int textW = Math.max(font.width(title), Math.max(font.width(line1), noServer ? 0 : font.width(line2)));
        int dotsW = Mode.values().length * 8;
        int w = Math.max(textW, dotsW) + pad * 2 + 3;
        int h = noServer ? pad * 2 + 22 : pad * 2 + 10 + 11 + 10 + 8;

        float scale = ClientConfig.infoScale / 100f;
        int sw = g.guiWidth();
        int sh = g.guiHeight();
        int margin = 6;
        int pw = Math.round(w * scale);
        int ph = Math.round(h * scale);
        int x, y;
        switch (ClientConfig.infoPosition) {
            case TOP_LEFT -> { x = margin; y = margin; }
            case TOP_CENTER -> { x = (sw - pw) / 2; y = margin; }
            case TOP_RIGHT -> { x = sw - pw - margin; y = margin; }
            case MIDDLE_LEFT -> { x = margin; y = (sh - ph) / 2; }
            case CENTER -> { x = (sw - pw) / 2; y = sh / 2 + 14; }
            case MIDDLE_RIGHT -> { x = sw - pw - margin; y = (sh - ph) / 2; }
            case BOTTOM_LEFT -> { x = margin; y = sh - ph - margin; }
            case BOTTOM_CENTER -> { x = (sw - pw) / 2; y = sh - ph - 62; }
            default -> { x = sw - pw - margin; y = sh - ph - margin; }
        }

        int bgAlpha = Math.round(ClientConfig.panelOpacity * 2.3f);
        int accent = noServer ? 0xFFFF5555 : accent(0);
        int text = ClientConfig.infoTextColor;
        boolean shadow = ClientConfig.infoShadow;

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);

        // Fundo com cantos "arredondados" (1 px cortado nos cantos)
        int bg = Colors.setAlpha(0x0B0F15, bgAlpha);
        g.fill(1, 0, w - 1, h, bg);
        g.fill(0, 1, 1, h - 1, bg);
        g.fill(w - 1, 1, w, h - 1, bg);
        // Borda sutil
        int border = Colors.setAlpha(0xFFFFFF, Math.round(bgAlpha * 0.12f));
        g.fill(1, 0, w - 1, 1, border);
        g.fill(1, h - 1, w - 1, h, border);
        // Barra de destaque animada
        g.fillGradient(0, 2, 2, h - 2, accent, noServer ? accent : accent(4));

        int tx = pad + 2;
        int ty = pad;
        g.text(font, title, tx, ty, Colors.setAlpha(accent, 255), shadow);
        ty += 11;
        g.text(font, line1, tx, ty, noServer ? 0xFFFF8080 : text, shadow);
        if (!noServer) {
            ty += 11;
            g.text(font, line2, tx, ty, Colors.withAlpha(text, 0.7f), shadow);
            ty += 12;
            Mode[] all = Mode.values();
            for (int i = 0; i < all.length; i++) {
                int dx = tx + i * 8;
                boolean cur = all[i] == mode;
                g.fill(dx, ty, dx + (cur ? 6 : 4), ty + 3, cur ? Colors.setAlpha(accent, 255) : Colors.setAlpha(0xFFFFFF, 70));
            }
        }
        g.pose().popMatrix();
    }

    private static void drawCrosshair(GuiGraphicsExtractor g, Minecraft mc, int count, boolean noServer, String label) {
        Font font = mc.font;
        Component c = noServer
                ? styled(Component.translatable("ultiminer.hud.no_server"))
                : styled(Component.translatable("ultiminer.hud.compact", Component.translatable(label), count));
        float scale = ClientConfig.infoScale / 100f;
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2 + 10;
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(scale, scale);
        int w = font.width(c);
        if (ClientConfig.panelOpacity > 0) {
            g.fill(-w / 2 - 3, -2, w / 2 + 3, 10, Colors.setAlpha(0x0B0F15, Math.round(ClientConfig.panelOpacity * 2.3f)));
        }
        g.text(font, c, -w / 2, 0, noServer ? 0xFFFF8080 : ClientConfig.infoTextColor, ClientConfig.infoShadow);
        g.fill(-w / 2 - 3, 10, w / 2 + 3, 11, noServer ? 0xFFFF5555 : accent(0));
        g.pose().popMatrix();
    }
}
