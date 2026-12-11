package dev.mibson.ultiminer;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Ultiminer {
    public static final String MOD_ID = "ultiminer";
    public static final Logger LOG = LoggerFactory.getLogger("Ultiminer");

    private Ultiminer() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
