package dev.mibson.ultiminer;

/** Formas de quebra disponíveis. */
public enum Mode {
    /** Blocos do mesmo tipo conectados (inclui diagonais e variantes de deepslate). */
    SAME_TYPE("ultiminer.mode.same_type"),
    /** Plano 3x3 em volta do bloco, de frente para o lado que você quebrou. */
    AREA_3X3("ultiminer.mode.area_3x3"),
    /** Túnel 1x2 (altura de um jogador) indo para frente. */
    TUNNEL_1X2("ultiminer.mode.tunnel_1x2"),
    /** Escada descendo (olhando para baixo) ou subindo (olhando para cima). */
    STAIRS("ultiminer.mode.stairs"),
    /** Forma, tamanho e filtro configuráveis no gerenciador. */
    CUSTOM_AREA("ultiminer.mode.custom_area");

    public final String translationKey;

    Mode(String translationKey) {
        this.translationKey = translationKey;
    }

    public Mode next(int delta) {
        Mode[] all = values();
        int i = Math.floorMod(ordinal() + delta, all.length);
        return all[i];
    }

    public static Mode byId(int id) {
        Mode[] all = values();
        return id >= 0 && id < all.length ? all[id] : SAME_TYPE;
    }

    /** Formas do modo personalizado. */
    public enum Shape {
        BOX, TUNNEL, STAIRS, LINE;

        public static Shape byId(int id) {
            Shape[] all = values();
            return id >= 0 && id < all.length ? all[id] : BOX;
        }
    }

    /** Filtro do modo personalizado. */
    public enum Filter {
        ALL, SAME_TYPE;

        public static Filter byId(int id) {
            Filter[] all = values();
            return id >= 0 && id < all.length ? all[id] : ALL;
        }
    }
}
