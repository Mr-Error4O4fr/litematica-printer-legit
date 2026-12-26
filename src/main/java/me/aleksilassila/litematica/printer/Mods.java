package me.aleksilassila.litematica.printer;

import net.fabricmc.loader.api.FabricLoader;

/** Which schematic mods are installed, and others the printer has to mind. */
public final class Mods {
    public static final boolean LITEMATICA = FabricLoader.getInstance().isModLoaded("litematica");
    public static final boolean BUILDPRINT = FabricLoader.getInstance().isModLoaded("buildprint");
    public static final boolean TWEAKEROO = FabricLoader.getInstance().isModLoaded("tweakeroo");

    private Mods() {
    }
}
