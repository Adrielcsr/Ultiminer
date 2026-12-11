package dev.mibson.ultiminer.client.gui;

import dev.mibson.ultiminer.client.Colors;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Componentes desenhados à mão para o gerenciador (sem depender dos widgets do vanilla). */
public final class Widgets {
    private Widgets() {}

    public static final int TEXT = 0xFFE8ECF2;
    public static final int MUTED = 0xFF8B95A5;
    public static final int SURFACE = 0xFF1A212B;
    public static final int SURFACE_HOVER = 0xFF242D3A;
    public static final int LINE = 0xFF2C3644;

    /** Cor de destaque atual (muda com o tema escolhido). */
    public static Supplier<Integer> accent = () -> 0xFF3FD8FF;

    public abstract static class W {
        public int x, y, w, h;

        W(int x, int y, int w, int h) {
            this.x = x; this.y = y; this.w = w; this.h = h;
        }

        boolean over(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }

        abstract void draw(GuiGraphicsExtractor g, Font font, int mx, int my);

        boolean click(double mx, double my) { return false; }
        void drag(double mx, double my) { }
        void release() { }
        boolean scroll(double mx, double my, double delta) { return false; }
    }

    static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 1, y, x + w - 1, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** Texto do rótulo acima do controle. */
    public static class Label extends W {
        final Component text;
        final int color;

        public Label(int x, int y, Component text, int color) {
            super(x, y, 0, 9);
            this.text = text; this.color = color;
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int mx, int my) {
            g.text(font, text, x, y, color, false);
        }
    }

    /** Interruptor liga/desliga. */
    public static class Toggle extends W {
        final Component label;
        final Supplier<Boolean> get;
        final Consumer<Boolean> set;

        public Toggle(int x, int y, int w, Component label, Supplier<Boolean> get, Consumer<Boolean> set) {
            super(x, y, w, 14);
            this.label = label; this.get = get; this.set = set;
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int mx, int my) {
            boolean on = get.get();
            boolean hover = over(mx, my);
            box(g, x, y, w, h, hover ? SURFACE_HOVER : SURFACE);
            g.text(font, label, x + 6, y + 3, TEXT, false);
            int sx = x + w - 26;
            int sy = y + 3;
            box(g, sx, sy, 20, 8, on ? Colors.setAlpha(accent.get(), 200) : 0xFF3A4452);
            int knob = on ? sx + 12 : sx + 1;
            box(g, knob, sy + 1, 7, 6, 0xFFFFFFFF);
        }

        @Override
        boolean click(double mx, double my) {
            if (!over(mx, my)) return false;
            set.accept(!get.get());
            return true;
        }
    }

    /** Botões lado a lado, um selecionado. */
    public static class Segmented extends W {
        final List<Component> options;
        final IntSupplier get;
        final IntConsumer set;

        public Segmented(int x, int y, int w, List<Component> options, IntSupplier get, IntConsumer set) {
            super(x, y, w, 14);
            this.options = options; this.get = get; this.set = set;
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int mx, int my) {
            int n = options.size();
            int sel = get.getAsInt();
            for (int i = 0; i < n; i++) {
                int bx = x + (w * i) / n;
                int bw = (w * (i + 1)) / n - (w * i) / n - 2;
                boolean hover = mx >= bx && mx < bx + bw && my >= y && my < y + h;
                boolean on = i == sel;
                int bg = on ? Colors.setAlpha(accent.get(), 60) : (hover ? SURFACE_HOVER : SURFACE);
                box(g, bx, y, bw, h, bg);
                if (on) g.fill(bx + 2, y + h - 2, bx + bw - 2, y + h - 1, accent.get());
                Component c = options.get(i);
                int tw = font.width(c);
                g.text(font, c, bx + (bw - tw) / 2, y + 3, on ? 0xFFFFFFFF : MUTED, false);
            }
        }

        @Override
        boolean click(double mx, double my) {
            if (!over(mx, my)) return false;
            int n = options.size();
            int i = (int) ((mx - x) * n / w);
            set.accept(Math.max(0, Math.min(n - 1, i)));
            return true;
        }
    }

    /** Barra deslizante com valor inteiro. */
    public static class Slider extends W {
        final int min, max;
        final IntSupplier get;
        final IntConsumer set;
        final java.util.function.IntFunction<String> fmt;
        boolean dragging;
        int trackW = 1;

        public Slider(int x, int y, int w, int min, int max, IntSupplier get, IntConsumer set,
                      java.util.function.IntFunction<String> fmt) {
            super(x, y, w, 14);
            this.min = min; this.max = max; this.get = get; this.set = set; this.fmt = fmt;
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int mx, int my) {
            int v = get.getAsInt();
            String label = fmt.apply(v);
            int lw = font.width(label) + 10;
            int tx = x;
            int tw = w - lw;
            trackW = tw;
            float f = max == min ? 0 : (v - min) / (float) (max - min);
            int ty = y + 6;
            box(g, tx, ty, tw, 3, 0xFF3A4452);
            box(g, tx, ty, Math.max(3, Math.round(tw * f)), 3, accent.get());
            int kx = tx + Math.round((tw - 8) * f);
            boolean hover = over(mx, my) || dragging;
            box(g, kx, y + 2, 8, 10, hover ? 0xFFFFFFFF : 0xFFD9DEE6);
            g.text(font, label, x + w - lw + 6, y + 3, TEXT, false);
        }

        private void setFrom(double mx) {
            float f = (float) ((mx - x - 4) / Math.max(1, trackW - 8));
            f = Math.max(0, Math.min(1, f));
            set.accept(Math.round(min + f * (max - min)));
        }

        @Override
        boolean click(double mx, double my) {
            if (!over(mx, my)) return false;
            dragging = true;
            setFrom(mx);
            return true;
        }

        @Override
        void drag(double mx, double my) {
            if (dragging) setFrom(mx);
        }

        @Override
        void release() {
            dragging = false;
        }

        @Override
        boolean scroll(double mx, double my, double delta) {
            if (!over(mx, my)) return false;
            int step = Math.max(1, (max - min) / 20);
            set.accept(Math.max(min, Math.min(max, get.getAsInt() + (delta > 0 ? step : -step))));
            return true;
        }
    }

    /** Paleta de cores. */
    public static class Swatches extends W {
        final int[] colors;
        final IntSupplier get;
        final IntConsumer set;

        public Swatches(int x, int y, int w, int[] colors, IntSupplier get, IntConsumer set) {
            super(x, y, w, 14);
            this.colors = colors; this.get = get; this.set = set;
        }

        int cell() {
            return Math.min(14, w / colors.length);
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int mx, int my) {
            int c = cell();
            int cur = get.getAsInt() & 0xFFFFFF;
            for (int i = 0; i < colors.length; i++) {
                int cx = x + i * c;
                boolean sel = (colors[i] & 0xFFFFFF) == cur;
                boolean hover = mx >= cx && mx < cx + c && my >= y && my < y + h;
                if (sel) box(g, cx, y, c - 1, h, 0xFFFFFFFF);
                else if (hover) box(g, cx, y, c - 1, h, 0xFF9AA5B5);
                box(g, cx + 2, y + 2, c - 5, h - 4, colors[i] | 0xFF000000);
            }
        }

        @Override
        boolean click(double mx, double my) {
            if (!over(mx, my)) return false;
            int i = (int) ((mx - x) / cell());
            if (i < 0 || i >= colors.length) return false;
            set.accept(colors[i] | 0xFF000000);
            return true;
        }
    }

    /** Grade 3x3 para escolher a posição na tela. */
    public static class PositionGrid extends W {
        final IntSupplier get;
        final IntConsumer set;

        public PositionGrid(int x, int y, IntSupplier get, IntConsumer set) {
            super(x, y, 54, 32);
            this.get = get; this.set = set;
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int mx, int my) {
            box(g, x, y, w, h, SURFACE);
            int sel = get.getAsInt();
            for (int i = 0; i < 9; i++) {
                int cx = x + 3 + (i % 3) * 17;
                int cy = y + 3 + (i / 3) * 9;
                boolean hover = mx >= cx && mx < cx + 15 && my >= cy && my < cy + 8;
                int col = i == sel ? accent.get() : (hover ? 0xFF5A6678 : 0xFF333D4B);
                box(g, cx, cy, 15, 8, col);
            }
        }

        @Override
        boolean click(double mx, double my) {
            if (!over(mx, my)) return false;
            int col = (int) ((mx - x - 3) / 17);
            int row = (int) ((my - y - 3) / 9);
            if (col < 0 || col > 2 || row < 0 || row > 2) return false;
            set.accept(row * 3 + col);
            return true;
        }
    }

    /** Botão simples. */
    public static class Button extends W {
        final Component label;
        final Runnable action;
        final boolean primary;

        public Button(int x, int y, int w, Component label, boolean primary, Runnable action) {
            super(x, y, w, 16);
            this.label = label; this.action = action; this.primary = primary;
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int mx, int my) {
            boolean hover = over(mx, my);
            int bg = primary ? Colors.setAlpha(accent.get(), hover ? 230 : 190) : (hover ? SURFACE_HOVER : SURFACE);
            box(g, x, y, w, h, bg);
            int tw = font.width(label);
            g.text(font, label, x + (w - tw) / 2, y + 4, primary ? 0xFF0B0F15 : TEXT, false);
        }

        @Override
        boolean click(double mx, double my) {
            if (!over(mx, my)) return false;
            action.run();
            return true;
        }
    }

    /** Chips de tema: cada um define as duas cores do contorno. */
    public static class Themes extends W {
        public record Theme(Component name, int c1, int c2) {}

        final List<Theme> themes;
        final Consumer<Theme> apply;

        public Themes(int x, int y, int w, List<Theme> themes, Consumer<Theme> apply) {
            super(x, y, w, 14);
            this.themes = themes; this.apply = apply;
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int mx, int my) {
            int n = themes.size();
            for (int i = 0; i < n; i++) {
                int bx = x + (w * i) / n;
                int bw = (w * (i + 1)) / n - (w * i) / n - 2;
                boolean hover = mx >= bx && mx < bx + bw && my >= y && my < y + h;
                Theme t = themes.get(i);
                box(g, bx, y, bw, h, hover ? SURFACE_HOVER : SURFACE);
                g.fillGradient(bx + 2, y + h - 3, bx + bw - 2, y + h - 1, t.c1() | 0xFF000000, t.c2() | 0xFF000000);
                int tw = font.width(t.name());
                g.text(font, t.name(), bx + (bw - tw) / 2, y + 2, hover ? 0xFFFFFFFF : MUTED, false);
            }
        }

        @Override
        boolean click(double mx, double my) {
            if (!over(mx, my)) return false;
            int n = themes.size();
            int i = (int) ((mx - x) * n / w);
            apply.accept(themes.get(Math.max(0, Math.min(n - 1, i))));
            return true;
        }
    }
}
