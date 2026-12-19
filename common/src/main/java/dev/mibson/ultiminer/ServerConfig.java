package dev.mibson.ultiminer;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Config do servidor: config/ultiminer-server.properties */
public final class ServerConfig {
    public static int maxBlocks = 64;
    public static int maxRange = 16;
    public static int maxAreaSize = 9;
    public static float exhaustionPerBlock = 0.025f;
    public static boolean requireCorrectTool = true;
    public static boolean protectTool = true;
    public static boolean stopWhenHungry = true;
    public static boolean gatherDrops = true;
    public static boolean containersNeedSneak = true;
    public static boolean harvestEnabled = true;
    public static boolean harvestReplant = true;
    public static int harvestMaxBlocks = 128;

    private ServerConfig() {}

    public static void load(Path configDir) {
        Path file = configDir.resolve("ultiminer-server.properties");
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                p.load(r);
            } catch (IOException e) {
                Ultiminer.LOG.warn("Nao consegui ler {}: {}", file, e.toString());
            }
        }
        maxBlocks = clamp(intOf(p, "maxBlocks", maxBlocks), 1, 1024);
        maxRange = clamp(intOf(p, "maxRange", maxRange), 1, 64);
        maxAreaSize = clamp(intOf(p, "maxAreaSize", maxAreaSize), 1, 32);
        exhaustionPerBlock = Math.max(0f, floatOf(p, "exhaustionPerBlock", exhaustionPerBlock));
        requireCorrectTool = boolOf(p, "requireCorrectTool", requireCorrectTool);
        protectTool = boolOf(p, "protectTool", protectTool);
        stopWhenHungry = boolOf(p, "stopWhenHungry", stopWhenHungry);
        gatherDrops = boolOf(p, "gatherDrops", gatherDrops);
        containersNeedSneak = boolOf(p, "containersNeedSneak", containersNeedSneak);
        harvestEnabled = boolOf(p, "harvestEnabled", harvestEnabled);
        harvestReplant = boolOf(p, "harvestReplant", harvestReplant);
        harvestMaxBlocks = clamp(intOf(p, "harvestMaxBlocks", harvestMaxBlocks), 1, 1024);
        save(file);
    }

    private static void save(Path file) {
        Properties p = new Properties();
        p.setProperty("maxBlocks", String.valueOf(maxBlocks));
        p.setProperty("maxRange", String.valueOf(maxRange));
        p.setProperty("maxAreaSize", String.valueOf(maxAreaSize));
        p.setProperty("exhaustionPerBlock", String.valueOf(exhaustionPerBlock));
        p.setProperty("requireCorrectTool", String.valueOf(requireCorrectTool));
        p.setProperty("protectTool", String.valueOf(protectTool));
        p.setProperty("stopWhenHungry", String.valueOf(stopWhenHungry));
        p.setProperty("gatherDrops", String.valueOf(gatherDrops));
        p.setProperty("containersNeedSneak", String.valueOf(containersNeedSneak));
        p.setProperty("harvestEnabled", String.valueOf(harvestEnabled));
        p.setProperty("harvestReplant", String.valueOf(harvestReplant));
        p.setProperty("harvestMaxBlocks", String.valueOf(harvestMaxBlocks));
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                p.store(w, """
                        Ultiminer - config do servidor
                         maxBlocks: maximo de blocos extras por quebra
                         maxRange: distancia maxima (em blocos) do bloco original
                         maxAreaSize: maior largura/altura/profundidade aceita na area personalizada
                         exhaustionPerBlock: fome extra gasta por bloco (vanilla ja gasta 0.005)
                         requireCorrectTool: so quebra blocos que a ferramenta da drop (ex.: minerio com picareta)
                         protectTool: para antes da ferramenta quebrar
                         stopWhenHungry: para quando a barra de fome zera
                         gatherDrops: junta os itens e XP no bloco que voce quebrou
                         containersNeedSneak: baus/barris com itens so quebram com o Ultiminer se o jogador estiver agachado
                         harvestEnabled: botao direito numa plantacao com o Ultiminer ativo colhe a plantacao inteira
                         harvestReplant: replanta usando a semente dos drops (ou do inventario)
                         harvestMaxBlocks: maximo de plantas colhidas de uma vez""");
            }
        } catch (IOException e) {
            Ultiminer.LOG.warn("Nao consegui salvar {}: {}", file, e.toString());
        }
    }

    static int intOf(Properties p, String k, int def) {
        try { return Integer.parseInt(p.getProperty(k, String.valueOf(def)).trim()); }
        catch (NumberFormatException e) { return def; }
    }

    static float floatOf(Properties p, String k, float def) {
        try { return Float.parseFloat(p.getProperty(k, String.valueOf(def)).trim()); }
        catch (NumberFormatException e) { return def; }
    }

    static boolean boolOf(Properties p, String k, boolean def) {
        String v = p.getProperty(k);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
