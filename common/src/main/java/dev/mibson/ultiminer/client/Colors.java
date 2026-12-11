package dev.mibson.ultiminer.client;

/** Utilitários de cor ARGB. */
public final class Colors {
    private Colors() {}

    public static int withAlpha(int argb, float mul) {
        int a = (int) (((argb >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, mul)));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    public static int setAlpha(int argb, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (argb & 0x00FFFFFF);
    }

    public static int lerp(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((c1 >>> 24) & 0xFF) + (((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t);
        int r = (int) (((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * t);
        int g = (int) (((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * t);
        int b = (int) ((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** hue 0..1 (dá a volta), saturação e brilho 0..1. */
    public static int hsv(float hue, float sat, float val) {
        hue = hue - (float) Math.floor(hue);
        int h = (int) (hue * 6);
        float f = hue * 6 - h;
        float p = val * (1 - sat);
        float q = val * (1 - f * sat);
        float t = val * (1 - (1 - f) * sat);
        float r, g, b;
        switch (h) {
            case 0 -> { r = val; g = t; b = p; }
            case 1 -> { r = q; g = val; b = p; }
            case 2 -> { r = p; g = val; b = t; }
            case 3 -> { r = p; g = q; b = val; }
            case 4 -> { r = t; g = p; b = val; }
            default -> { r = val; g = p; b = q; }
        }
        return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    /**
     * Cor do contorno num ponto, de acordo com o estilo escolhido.
     * @param dist distância do ponto até o bloco mirado
     * @param time tempo em ticks (já multiplicado pela velocidade)
     */
    public static int outline(ClientConfig.OutlineStyle style, int c1, int c2, double dist, float time) {
        return switch (style) {
            case STATIC -> c1;
            case PULSE -> lerp(c1, c2, (float) (0.5 + 0.5 * Math.sin(time * 0.2)));
            case WAVE -> lerp(c1, c2, (float) (0.5 + 0.5 * Math.sin(dist * 0.9 - time * 0.35)));
            case RAINBOW -> setAlpha(hsv((float) (time * 0.012 + dist * 0.06), 0.65f, 1f), (c1 >>> 24) & 0xFF);
        };
    }
}
