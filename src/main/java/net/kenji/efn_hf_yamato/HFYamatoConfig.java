package net.kenji.efn_hf_yamato;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Common config (server logic reads it, so it is COMMON rather than CLIENT).
 * These are the HF-Yamato options carried over from ef_uchigatana_adjustments.
 * The old "Yamato-Like HF-Blade" master switch is gone: the HF-Yamato item is always the Yamato version,
 * and EFN's own HF-Blade is no longer touched at all.
 */
public final class HFYamatoConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue KEEP_SHEATHED;
    public static final ForgeConfigSpec.BooleanValue CHANGE_DOUBLE_JUMP_ANIM;
    public static final ForgeConfigSpec.BooleanValue UNSHEATH_ON_INTERRUPTED_SHEATH;
    public static final ForgeConfigSpec.BooleanValue CANCEL_SPEED_BOOST;
    public static final ForgeConfigSpec.BooleanValue DISABLE_SPRINT_SHEATH;

    public static final ForgeConfigSpec SPEC;

    static {
        BUILDER.push("HF-Yamato");
        KEEP_SHEATHED = BUILDER
                .comment("If 'true', the HF-Yamato stays sheathed when you switch weapons, guard, dodge (Yamato steps) or double jump.",
                        "If 'false', EFN's HF-Blade behaviour is used (those actions draw the blade).")
                .define("Keep HF-Yamato Sheathed", true);
        CHANGE_DOUBLE_JUMP_ANIM = BUILDER
                .comment("If 'true', the HF-Yamato double jump uses Epic Fight's flip animation (from the Phantom Ascent skill).")
                .define("Change Double Jump Animation", true);
        UNSHEATH_ON_INTERRUPTED_SHEATH = BUILDER
                .comment("If a sheathing animation is interrupted before the blade reaches the sheath (dodge, double jump, etc.),",
                        "set the weapon to unsheathed instead of forcing the sheathed render.")
                .define("Unsheath When Sheathing Is Interrupted", true);
        CANCEL_SPEED_BOOST = BUILDER
                .comment("If 'true', the HF-Yamato does not get the HF-Blade's sprint speed boost.")
                .define("Cancel Sprint Speed Boost", true);
        DISABLE_SPRINT_SHEATH = BUILDER
                .comment("If 'true', sprinting no longer sheathes the HF-Yamato; press the 'Special Ability 2' key (Invincible Lib) to sheath.")
                .define("Disable Sprint Sheath", true);
        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    /** Safe read: falls back to the default before the config file is loaded. */
    public static boolean get(ForgeConfigSpec.BooleanValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private HFYamatoConfig() {}
}
