package dev.mibson.ultiminer.client.gui;

import dev.mibson.ultiminer.Mode;
import dev.mibson.ultiminer.client.ClientConfig;
import dev.mibson.ultiminer.client.Colors;
import dev.mibson.ultiminer.client.HudRenderer;
import dev.mibson.ultiminer.client.UltimineClient;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Gerenciador do Ultiminer (tecla \). A parte que muda entre versões do jogo
 * (assinatura do método de desenho) fica numa subclasse em cada projeto.
 */
public class ManagerScreen extends Screen {
    public static final String VERSION = "1.3.0";

    private enum Tab {
        OUTLINE("ultiminer.gui.tab.outline"),
        INFO("ultiminer.gui.tab.info"),
        MODES("ultiminer.gui.tab.modes"),
        GENERAL("ultiminer.gui.tab.general");

        final String key;

        Tab(String key) {
            this.key = key;
        }
    }

    private static final int[] PALETTE = {
            0x3FD8FF, 0x2E7BFF, 0x8B5CF6, 0xE879F9, 0xFF4D6D, 0xFF8A3D,
            0xFFD23F, 0x7CFF6B, 0x22C55E, 0x14B8A6, 0xFFFFFF, 0x9CA3AF, 0x1F2937
    };

    private static final List<Widgets.Themes.Theme> THEMES = List.of(
            new Widgets.Themes.Theme(Component.translatable("ultiminer.gui.theme.sun"), 0xFFE066, 0xFFF6C2),
            new Widgets.Themes.Theme(Component.translatable("ultiminer.gui.theme.ice"), 0x3FD8FF, 0xFFFFFF),
            new Widgets.Themes.Theme(Component.translatable("ultiminer.gui.theme.fire"), 0xFF4D2E, 0xFFD23F),
            new Widgets.Themes.Theme(Component.translatable("ultiminer.gui.theme.emerald"), 0x22C55E, 0xB8FFB0),
            new Widgets.Themes.Theme(Component.translatable("ultiminer.gui.theme.amethyst"), 0x8B5CF6, 0xF0ABFC),
            new Widgets.Themes.Theme(Component.translatable("ultiminer.gui.theme.gold"), 0xFFB020, 0xFFF3B0));

    private static Tab tab = Tab.OUTLINE;

    private final List<Widgets.W> widgets = new ArrayList<>();
    private int px, py, pw, ph;
    private int mouseX = -1, mouseY = -1;

    public ManagerScreen() {
        super(Component.translatable("ultiminer.gui.title"));
        Widgets.accent = () -> Colors.setAlpha(HudRenderer.accent(0), 255);
    }

    @Override
    protected void init() {
        pw = Math.min(430, width - 16);
        ph = Math.min(272, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        build();
    }

    private void build() {
        widgets.clear();
        int cx = px + 112;
        int cw = pw - 122;
        int y = py + 36;
        int half = (cw - 8) / 2;
        switch (tab) {
            case OUTLINE -> {
                int third = (cw - 12) / 3;
                widgets.add(new Widgets.Toggle(cx, y, third, tr("ultiminer.gui.show_outline"),
                        () -> ClientConfig.showPreview, v -> ClientConfig.showPreview = v));
                widgets.add(new Widgets.Toggle(cx + third + 6, y, third, tr("ultiminer.gui.glow"),
                        () -> ClientConfig.outlineGlow, v -> ClientConfig.outlineGlow = v));
                widgets.add(new Widgets.Toggle(cx + (third + 6) * 2, y, third, tr("ultiminer.gui.fill"),
                        () -> ClientConfig.outlineFill, v -> ClientConfig.outlineFill = v));
                y += 22;
                y = label(cx, y, "ultiminer.gui.animation");
                widgets.add(new Widgets.Segmented(cx, y, cw, List.of(
                        tr("ultiminer.gui.anim.wave"), tr("ultiminer.gui.anim.pulse"),
                        tr("ultiminer.gui.anim.rainbow"), tr("ultiminer.gui.anim.static")),
                        () -> ClientConfig.outlineStyle.ordinal(),
                        i -> ClientConfig.outlineStyle = ClientConfig.OutlineStyle.values()[i]));
                y += 20;
                y = label(cx, y, "ultiminer.gui.color1");
                widgets.add(new Widgets.Swatches(cx, y, cw, PALETTE,
                        () -> ClientConfig.outlineColor, c -> ClientConfig.outlineColor = c));
                y += 20;
                y = label(cx, y, "ultiminer.gui.color2");
                widgets.add(new Widgets.Swatches(cx, y, cw, PALETTE,
                        () -> ClientConfig.outlineColorAlt, c -> ClientConfig.outlineColorAlt = c));
                y += 20;
                y = label(cx, y, "ultiminer.gui.themes");
                widgets.add(new Widgets.Themes(cx, y, cw, THEMES, t -> {
                    ClientConfig.outlineColor = 0xFF000000 | t.c1();
                    ClientConfig.outlineColorAlt = 0xFF000000 | t.c2();
                }));
                y += 20;
                int ly = y;
                int t3 = (cw - 12) / 3;
                label(cx, ly, "ultiminer.gui.width");
                label(cx + t3 + 6, ly, "ultiminer.gui.speed");
                y = label(cx + (t3 + 6) * 2, ly, "ultiminer.gui.fill_opacity");
                widgets.add(new Widgets.Slider(cx, y, t3, 1, 6,
                        () -> Math.round(ClientConfig.outlineWidth), v -> ClientConfig.outlineWidth = v,
                        v -> v + "px"));
                widgets.add(new Widgets.Slider(cx + t3 + 6, y, t3, 25, 300,
                        () -> ClientConfig.animationSpeed, v -> ClientConfig.animationSpeed = Math.round(v / 25f) * 25,
                        v -> v + "%"));
                widgets.add(new Widgets.Slider(cx + (t3 + 6) * 2, y, t3, 0, 60,
                        () -> ClientConfig.fillOpacity, v -> ClientConfig.fillOpacity = v,
                        v -> v + "%"));
            }
            case INFO -> {
                y = label(cx, y, "ultiminer.gui.info_style");
                widgets.add(new Widgets.Segmented(cx, y, cw, List.of(
                        tr("ultiminer.gui.info.panel"), tr("ultiminer.gui.info.action_bar"),
                        tr("ultiminer.gui.info.crosshair"), tr("ultiminer.gui.info.off")),
                        () -> ClientConfig.infoStyle.ordinal(),
                        i -> ClientConfig.infoStyle = ClientConfig.InfoStyle.values()[i]));
                y += 20;
                int top = y;
                y = label(cx, y, "ultiminer.gui.position");
                widgets.add(new Widgets.PositionGrid(cx, y,
                        () -> ClientConfig.infoPosition.ordinal(),
                        i -> ClientConfig.infoPosition = ClientConfig.InfoPosition.values()[i]));
                int rx = cx + 64;
                int rw = cw - 64;
                int ry = label(rx, top, "ultiminer.gui.font");
                widgets.add(new Widgets.Segmented(rx, ry, rw, List.of(
                        tr("ultiminer.gui.font.default"), tr("ultiminer.gui.font.uniform")),
                        () -> ClientConfig.infoFont.ordinal(),
                        i -> ClientConfig.infoFont = ClientConfig.InfoFont.values()[i]));
                widgets.add(new Widgets.Toggle(rx, ry + 19, rw, tr("ultiminer.gui.shadow"),
                        () -> ClientConfig.infoShadow, v -> ClientConfig.infoShadow = v));
                y += 38;
                y = label(cx, y, "ultiminer.gui.text_color");
                widgets.add(new Widgets.Swatches(cx, y, cw, PALETTE,
                        () -> ClientConfig.infoTextColor, c -> ClientConfig.infoTextColor = c));
                y += 20;
                int ly = y;
                label(cx, ly, "ultiminer.gui.scale");
                y = label(cx + half + 8, ly, "ultiminer.gui.opacity");
                widgets.add(new Widgets.Slider(cx, y, half, 50, 200,
                        () -> ClientConfig.infoScale, v -> ClientConfig.infoScale = Math.round(v / 10f) * 10,
                        v -> v + "%"));
                widgets.add(new Widgets.Slider(cx + half + 8, y, half, 0, 100,
                        () -> ClientConfig.panelOpacity, v -> ClientConfig.panelOpacity = Math.round(v / 5f) * 5,
                        v -> v + "%"));
            }
            case MODES -> {
                y = label(cx, y, "ultiminer.gui.default_mode");
                List<Component> modes = Arrays.stream(Mode.values())
                        .map(m -> (Component) Component.translatable(m.translationKey + ".short")).toList();
                widgets.add(new Widgets.Segmented(cx, y, cw, modes,
                        () -> ClientConfig.lastMode.ordinal(), i -> ClientConfig.lastMode = Mode.byId(i)));
                y += 21;
                widgets.add(new Widgets.Label(cx, y, tr("ultiminer.gui.custom_area"), Widgets.TEXT));
                y += 12;
                y = label(cx, y, "ultiminer.gui.shape");
                widgets.add(new Widgets.Segmented(cx, y, cw, List.of(
                        tr("ultiminer.gui.shape.box"), tr("ultiminer.gui.shape.tunnel"),
                        tr("ultiminer.gui.shape.stairs"), tr("ultiminer.gui.shape.line")),
                        () -> ClientConfig.customShape.ordinal(),
                        i -> ClientConfig.customShape = Mode.Shape.byId(i)));
                y += 18;
                y = label(cx, y, "ultiminer.gui.filter");
                widgets.add(new Widgets.Segmented(cx, y, cw, List.of(
                        tr("ultiminer.gui.filter.all"), tr("ultiminer.gui.filter.same")),
                        () -> ClientConfig.customFilter.ordinal(),
                        i -> ClientConfig.customFilter = Mode.Filter.byId(i)));
                y += 18;
                int t3 = (cw - 12) / 3;
                label(cx, y, "ultiminer.gui.area_width");
                label(cx + t3 + 6, y, "ultiminer.gui.area_height");
                y = label(cx + (t3 + 6) * 2, y, "ultiminer.gui.area_length");
                widgets.add(new Widgets.Slider(cx, y, t3, 1, 9,
                        () -> ClientConfig.areaWidth, v -> ClientConfig.areaWidth = v, v -> String.valueOf(v)));
                widgets.add(new Widgets.Slider(cx + t3 + 6, y, t3, 1, 9,
                        () -> ClientConfig.areaHeight, v -> ClientConfig.areaHeight = v, v -> String.valueOf(v)));
                widgets.add(new Widgets.Slider(cx + (t3 + 6) * 2, y, t3, 1, 32,
                        () -> ClientConfig.areaDepth, v -> ClientConfig.areaDepth = v, v -> String.valueOf(v)));
                y += 19;
                widgets.add(new Widgets.Label(cx, y, tr("ultiminer.gui.server_limit"), Widgets.MUTED));
                y += 11;
                widgets.add(new Widgets.Label(cx, y, tr("ultiminer.gui.harvest_hint"), Widgets.MUTED));
            }
            case GENERAL -> {
                y = label(cx, y, "ultiminer.gui.activation");
                widgets.add(new Widgets.Segmented(cx, y, cw, List.of(
                        tr("ultiminer.gui.activation.hold"), tr("ultiminer.gui.activation.toggle")),
                        () -> ClientConfig.activation.ordinal(),
                        i -> ClientConfig.activation = ClientConfig.Activation.values()[i]));
                y += 20;
                y = label(cx, y, "ultiminer.gui.preview_limit");
                widgets.add(new Widgets.Slider(cx, y, cw, 8, 256,
                        () -> ClientConfig.previewLimit, v -> ClientConfig.previewLimit = Math.round(v / 8f) * 8,
                        v -> String.valueOf(v)));
                y += 24;
                widgets.add(new Widgets.Label(cx, y, tr("ultiminer.gui.keys"), Widgets.TEXT));
                y += 13;
                widgets.add(new Widgets.Label(cx, y, Component.translatable("ultiminer.gui.key.activate",
                        UltimineClient.KEY.getTranslatedKeyMessage()), Widgets.MUTED));
                y += 11;
                widgets.add(new Widgets.Label(cx, y, Component.translatable("ultiminer.gui.key.manager",
                        UltimineClient.MANAGER_KEY.getTranslatedKeyMessage()), Widgets.MUTED));
                y += 11;
                widgets.add(new Widgets.Label(cx, y, tr("ultiminer.gui.key.scroll"), Widgets.MUTED));
                y += 11;
                widgets.add(new Widgets.Label(cx, y, tr("ultiminer.gui.key.rebind"), Widgets.MUTED));
            }
        }

        // Abas
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            widgets.add(new TabButton(px + 8, py + 36 + i * 22, 94, t));
        }
        // Rodapé
        int by = py + ph - 24;
        widgets.add(new Widgets.Button(px + pw - 78, by, 70, tr("ultiminer.gui.done"), true, this::onClose));
        widgets.add(new Widgets.Button(px + pw - 156, by, 72, tr("ultiminer.gui.reset"), false, () -> {
            ClientConfig.resetDefaults();
            build();
        }));
    }

    private int label(int x, int y, String key) {
        widgets.add(new Widgets.Label(x, y, tr(key), Widgets.MUTED));
        return y + 11;
    }

    private static Component tr(String key) {
        return Component.translatable(key);
    }

    private class TabButton extends Widgets.W {
        final Tab t;

        TabButton(int x, int y, int w, Tab t) {
            super(x, y, w, 18);
            this.t = t;
        }

        @Override
        void draw(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, int mx, int my) {
            boolean sel = tab == t;
            boolean hover = over(mx, my);
            if (sel) {
                Widgets.box(g, x, y, w, h, Colors.setAlpha(Widgets.accent.get(), 40));
                g.fillGradient(x, y + 3, x + 2, y + h - 3, Widgets.accent.get(), HudRenderer.accent(4) | 0xFF000000);
            } else if (hover) {
                Widgets.box(g, x, y, w, h, Widgets.SURFACE);
            }
            g.text(font, tr(t.key), x + 9, y + 5, sel ? 0xFFFFFFFF : (hover ? Widgets.TEXT : Widgets.MUTED), false);
        }

        @Override
        boolean click(double mx, double my) {
            if (!over(mx, my)) return false;
            if (tab != t) {
                tab = t;
                build();
            }
            return true;
        }
    }

    /** Desenho do gerenciador. Chamado pela subclasse de cada versão. */
    protected void draw(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        int mx = mouseX, my = mouseY;

        // Pré-visualização das informações no lugar real da tela
        if (tab == Tab.INFO && mc.player != null) {
            HudRenderer.draw(g, mc, ClientConfig.lastMode, 23, false);
        }

        // Sombra e painel
        Widgets.box(g, px - 1, py - 1, pw + 2, ph + 2, 0x66000000);
        Widgets.box(g, px, py, pw, ph, 0xF00D1117);
        // Linha animada no topo
        int segs = 24;
        for (int i = 0; i < segs; i++) {
            int x1 = px + 1 + (pw - 2) * i / segs;
            int x2 = px + 1 + (pw - 2) * (i + 1) / segs;
            g.fill(x1, py, x2, py + 2, HudRenderer.accent(i * 0.6f) | 0xFF000000);
        }
        // Cabeçalho
        g.text(font, Component.literal("Ultiminer").withStyle(s -> s.withBold(true)), px + 12, py + 11, 0xFFFFFFFF, false);
        g.text(font, tr("ultiminer.gui.subtitle"), px + 12 + font.width("Ultiminer") + 10, py + 11, Widgets.MUTED, false);
        g.fill(px + 8, py + 28, px + pw - 8, py + 29, Widgets.LINE);
        // Separador da barra lateral
        g.fill(px + 106, py + 34, px + 107, py + ph - 30, Widgets.LINE);
        // Rodapé
        g.fill(px + 8, py + ph - 30, px + pw - 8, py + ph - 29, Widgets.LINE);
        g.text(font, Component.literal("v" + VERSION + "  ·  madi.dev"), px + 12, py + ph - 20, 0xFF5D6778, false);

        for (Widgets.W w : widgets) {
            w.draw(g, font, mx, my);
        }
    }

    @Override
    public void mouseMoved(double x, double y) {
        mouseX = (int) x;
        mouseY = (int) y;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        mouseX = (int) e.x();
        mouseY = (int) e.y();
        if (e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
            for (Widgets.W w : new ArrayList<>(widgets)) {
                if (w.click(e.x(), e.y())) {
                    ClientConfig.save();
                    return true;
                }
            }
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        mouseX = (int) e.x();
        mouseY = (int) e.y();
        for (Widgets.W w : widgets) w.drag(e.x(), e.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        for (Widgets.W w : widgets) w.release();
        ClientConfig.save();
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        for (Widgets.W w : widgets) {
            if (w.scroll(x, y, sy)) {
                ClientConfig.save();
                return true;
            }
        }
        return super.mouseScrolled(x, y, sx, sy);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (UltimineClient.MANAGER_KEY.matches(e)) {
            onClose();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public void onClose() {
        ClientConfig.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
