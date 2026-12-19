package dev.mibson.ultiminer.client;

import dev.mibson.ultiminer.Mode;
import dev.mibson.ultiminer.Ultiminer;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Config do cliente: config/ultiminer-client.properties (editável pelo gerenciador, tecla \). */
public final class ClientConfig {
    public enum OutlineStyle { WAVE, PULSE, RAINBOW, STATIC }
    public enum InfoStyle { PANEL, ACTION_BAR, CROSSHAIR, OFF }
    public enum InfoPosition { TOP_LEFT, TOP_CENTER, TOP_RIGHT, MIDDLE_LEFT, CENTER, MIDDLE_RIGHT, BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT }
    public enum InfoFont { DEFAULT, UNIFORM }
    public enum Activation { HOLD, TOGGLE }

    // Modos
    public static Mode lastMode = Mode.SAME_TYPE;
    public static int areaWidth = 3;
    public static int areaHeight = 3;
    public static int areaDepth = 3; // comprimento no modo personalizado
    public static Mode.Shape customShape = Mode.Shape.BOX;
    public static Mode.Filter customFilter = Mode.Filter.ALL;

    // Contorno
    public static boolean showPreview = true;
    public static OutlineStyle outlineStyle = OutlineStyle.WAVE;
    public static int outlineColor = 0xFF3FD8FF;
    public static int outlineColorAlt = 0xFFFFFFFF;
    public static float outlineWidth = 3.0f;
    public static boolean outlineGlow = true;
    public static int animationSpeed = 100; // %
    public static boolean outlineFill = true;
    public static int fillOpacity = 18; // %

    // Informações
    public static InfoStyle infoStyle = InfoStyle.PANEL;
    public static InfoPosition infoPosition = InfoPosition.TOP_LEFT;
    public static InfoFont infoFont = InfoFont.DEFAULT;
    public static int infoTextColor = 0xFFFFFFFF;
    public static boolean infoShadow = true;
    public static int infoScale = 100; // %
    public static int panelOpacity = 75; // %

    // Geral
    public static Activation activation = Activation.HOLD;
    public static int previewLimit = 64;

    private static Path file;

    private ClientConfig() {}

    public static void resetDefaults() {
        lastMode = Mode.SAME_TYPE;
        areaWidth = 3; areaHeight = 3; areaDepth = 3;
        customShape = Mode.Shape.BOX; customFilter = Mode.Filter.ALL;
        outlineFill = true; fillOpacity = 18;
        showPreview = true; outlineStyle = OutlineStyle.WAVE;
        outlineColor = 0xFF3FD8FF; outlineColorAlt = 0xFFFFFFFF;
        outlineWidth = 3.0f; outlineGlow = true; animationSpeed = 100;
        infoStyle = InfoStyle.PANEL; infoPosition = InfoPosition.TOP_LEFT; infoFont = InfoFont.DEFAULT;
        infoTextColor = 0xFFFFFFFF; infoShadow = true; infoScale = 100; panelOpacity = 75;
        activation = Activation.HOLD; previewLimit = 64;
    }

    public static void load(Path configDir) {
        file = configDir.resolve("ultiminer-client.properties");
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                p.load(r);
            } catch (IOException e) {
                Ultiminer.LOG.warn("Nao consegui ler {}: {}", file, e.toString());
            }
        }
        lastMode = enumOf(p, "lastMode", Mode.class, lastMode);
        areaWidth = clamp(intOf(p, "areaWidth", areaWidth), 1, 32);
        areaHeight = clamp(intOf(p, "areaHeight", areaHeight), 1, 32);
        areaDepth = clamp(intOf(p, "areaDepth", areaDepth), 1, 32);
        customShape = enumOf(p, "customShape", Mode.Shape.class, customShape);
        customFilter = enumOf(p, "customFilter", Mode.Filter.class, customFilter);

        showPreview = boolOf(p, "showPreview", showPreview);
        outlineStyle = enumOf(p, "outlineStyle", OutlineStyle.class, outlineStyle);
        if (p.containsKey("animatedOutline") && !p.containsKey("outlineStyle") && !boolOf(p, "animatedOutline", true)) {
            outlineStyle = OutlineStyle.STATIC; // config antigo (1.1.0)
        }
        outlineColor = colorOf(p, "outlineColor", outlineColor);
        outlineColorAlt = colorOf(p, "outlineColorAlt", outlineColorAlt);
        outlineWidth = Math.max(1f, Math.min(5f, floatOf(p, "outlineWidth", outlineWidth)));
        outlineGlow = boolOf(p, "outlineGlow", outlineGlow);
        animationSpeed = clamp(intOf(p, "animationSpeed", animationSpeed), 25, 300);
        outlineFill = boolOf(p, "outlineFill", outlineFill);
        fillOpacity = clamp(intOf(p, "fillOpacity", fillOpacity), 0, 100);

        infoStyle = enumOf(p, "infoStyle", InfoStyle.class, infoStyle);
        infoPosition = enumOf(p, "infoPosition", InfoPosition.class, infoPosition);
        infoFont = enumOf(p, "infoFont", InfoFont.class, infoFont);
        infoTextColor = colorOf(p, "infoTextColor", infoTextColor);
        infoShadow = boolOf(p, "infoShadow", infoShadow);
        infoScale = clamp(intOf(p, "infoScale", infoScale), 50, 200);
        panelOpacity = clamp(intOf(p, "panelOpacity", panelOpacity), 0, 100);

        activation = enumOf(p, "activation", Activation.class, activation);
        previewLimit = clamp(intOf(p, "previewLimit", previewLimit), 1, 1024);
        save();
    }

    public static void save() {
        if (file == null) return;
        Properties p = new Properties();
        p.setProperty("lastMode", lastMode.name());
        p.setProperty("areaWidth", String.valueOf(areaWidth));
        p.setProperty("areaHeight", String.valueOf(areaHeight));
        p.setProperty("areaDepth", String.valueOf(areaDepth));
        p.setProperty("customShape", customShape.name());
        p.setProperty("customFilter", customFilter.name());
        p.setProperty("showPreview", String.valueOf(showPreview));
        p.setProperty("outlineStyle", outlineStyle.name());
        p.setProperty("outlineColor", hex(outlineColor));
        p.setProperty("outlineColorAlt", hex(outlineColorAlt));
        p.setProperty("outlineWidth", String.valueOf(outlineWidth));
        p.setProperty("outlineGlow", String.valueOf(outlineGlow));
        p.setProperty("animationSpeed", String.valueOf(animationSpeed));
        p.setProperty("outlineFill", String.valueOf(outlineFill));
        p.setProperty("fillOpacity", String.valueOf(fillOpacity));
        p.setProperty("infoStyle", infoStyle.name());
        p.setProperty("infoPosition", infoPosition.name());
        p.setProperty("infoFont", infoFont.name());
        p.setProperty("infoTextColor", hex(infoTextColor));
        p.setProperty("infoShadow", String.valueOf(infoShadow));
        p.setProperty("infoScale", String.valueOf(infoScale));
        p.setProperty("panelOpacity", String.valueOf(panelOpacity));
        p.setProperty("activation", activation.name());
        p.setProperty("previewLimit", String.valueOf(previewLimit));
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                p.store(w, " Ultiminer - config do cliente. Use o gerenciador no jogo (tecla \\) para editar.");
            }
        } catch (IOException e) {
            Ultiminer.LOG.warn("Nao consegui salvar {}: {}", file, e.toString());
        }
    }

    private static String hex(int c) {
        return String.format("%08X", c);
    }

    private static int intOf(Properties p, String k, int def) {
        try { return Integer.parseInt(p.getProperty(k, String.valueOf(def)).trim()); }
        catch (NumberFormatException e) { return def; }
    }

    private static float floatOf(Properties p, String k, float def) {
        try { return Float.parseFloat(p.getProperty(k, String.valueOf(def)).trim()); }
        catch (NumberFormatException e) { return def; }
    }

    private static boolean boolOf(Properties p, String k, boolean def) {
        String v = p.getProperty(k);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    private static <E extends Enum<E>> E enumOf(Properties p, String k, Class<E> type, E def) {
        String v = p.getProperty(k);
        if (v == null) return def;
        try { return Enum.valueOf(type, v.trim()); }
        catch (IllegalArgumentException e) { return def; }
    }

    private static int colorOf(Properties p, String k, int def) {
        try {
            return (int) Long.parseLong(p.getProperty(k, hex(def)).trim().replace("#", ""), 16);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
