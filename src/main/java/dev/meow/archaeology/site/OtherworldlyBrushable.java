package dev.meow.archaeology.site;

/** Implemented by every suspicious block entity (through a mixin): whether it is a Nether or End find. */
public interface OtherworldlyBrushable {
    /**
     * True for blocks in {@code meow_archaeology:needs_otherworldly_brush} and for blocks that still hold one of this
     * mod's Nether or End loot tables. The setting that turns the rule off is not checked here.
     */
    boolean meow_archaeology$needsOtherworldlyBrush();
}
