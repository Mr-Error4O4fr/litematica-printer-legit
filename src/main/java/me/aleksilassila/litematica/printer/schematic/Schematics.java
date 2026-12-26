package me.aleksilassila.litematica.printer.schematic;

import me.aleksilassila.litematica.printer.Mods;

/** Picks the sources for the installed schematic mods; only those classes get loaded. */
public final class Schematics {
    private Schematics() {
    }

    public static SchematicSource create() {
        if (Mods.LITEMATICA && Mods.BUILDPRINT) {
            return new CombinedSource(new LitematicaSource(), new BuildprintSource());
        }
        if (Mods.LITEMATICA) {
            return new LitematicaSource();
        }
        return Mods.BUILDPRINT ? new BuildprintSource() : new NoSource();
    }
}
