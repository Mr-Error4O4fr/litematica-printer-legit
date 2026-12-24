package me.aleksilassila.litematica.printer.legit;

import net.minecraft.world.item.Item;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/**
 * Input and diagnostics of one planning attempt.
 * With {@code fixedHit} (option "rotate" off) only the block the crosshair already points at is considered.
 */
public class PlanRequest {
    public final @Nullable BlockHitResult fixedHit;
    private SkipReason reason = SkipReason.NONE;
    private Item missing = null;

    public PlanRequest(@Nullable BlockHitResult fixedHit) {
        this.fixedHit = fixedHit;
    }

    /** Remembers the most informative reason why no plan was found. */
    public void note(SkipReason reason) {
        if (reason.ordinal() > this.reason.ordinal()) {
            this.reason = reason;
        }
    }

    /** A guide would fit here, but the player lacks this item. */
    public void noteMissing(Item item) {
        note(SkipReason.NO_ITEM);
        missing = item;
    }

    public @Nullable Item missing() {
        return missing;
    }

    public SkipReason reason() {
        return reason;
    }

    public void reset() {
        reason = SkipReason.NONE;
        missing = null;
    }

    /** Ordered from least to most informative. */
    public enum SkipReason {
        NONE("unbekannt"),
        NO_ITEM("Item fehlt im Inventar"),
        NOT_IN_HOTBAR("Item nicht in der Hotbar (hotbarOnly)"),
        NO_SUPPORT("kein Block zum Anklicken"),
        NO_VISIBLE_FACE("keine sichtbare Fläche"),
        OUT_OF_REACH("außer Reichweite"),
        BLOCKED("Sicht verdeckt"),
        NOT_AT_CROSSHAIR("nicht im Fadenkreuz"),
        MUST_NOT_SNEAK("geht nur ohne Schleichen"),
        CANNOT_PLACE("lässt sich dort nicht setzen"),
        WRONG_RESULT("Ausrichtung von hier aus nicht erreichbar"),
        WRONG_BLOCK("dort steht ein anderer Block"),
        NO_SLOT("kein Hotbar-Platz zum Tauschen (pickBlockableSlots)"),
        REJECTED("der Server nimmt den Block nicht an, später erneut");

        public final String text;

        SkipReason(String text) {
            this.text = text;
        }
    }
}
