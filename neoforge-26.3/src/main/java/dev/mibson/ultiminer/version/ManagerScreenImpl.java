package dev.mibson.ultiminer.version;

import dev.mibson.ultiminer.client.gui.ManagerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Parte do gerenciador que depende da versão do jogo (Minecraft 26.3). */
public final class ManagerScreenImpl extends ManagerScreen {
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        draw(g);
    }

    public static void open() {
        Minecraft.getInstance().gui.setScreen(new ManagerScreenImpl());
    }
}
