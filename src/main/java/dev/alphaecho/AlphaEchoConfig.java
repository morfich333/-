package dev.alphaecho;

import net.minecraftforge.common.ForgeConfigSpec;

public final class AlphaEchoConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue ENABLE_ALPHA_FOG;
    public static final ForgeConfigSpec.BooleanValue DISABLE_SPRINT;
    public static final ForgeConfigSpec.BooleanValue INSTANT_FOOD_HEAL;
    public static final ForgeConfigSpec.BooleanValue ENABLE_STRUCTURES;
    public static final ForgeConfigSpec.BooleanValue ENABLE_EVENTS;
    public static final ForgeConfigSpec.BooleanValue WRITE_DESKTOP_LOGS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_WORLD_DECAY;
    public static final ForgeConfigSpec.IntValue DECAY_MINUTES_TO_COLLAPSE;
    public static final ForgeConfigSpec.IntValue MIN_EVENT_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.IntValue MAX_EVENT_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.IntValue STRUCTURE_CHANCE_ONE_IN;

    public static final ForgeConfigSpec SPEC;

    static {
        BUILDER.push("alpha_mechanics");
        ENABLE_ALPHA_FOG = BUILDER
                .comment("Enable nostalgic pale-blue Alpha horizon fog.")
                .define("enableAlphaFog", true);
        DISABLE_SPRINT = BUILDER
                .comment("Disable sprinting like Minecraft Alpha 1.1.2 for slower, tense exploration.")
                .define("disableSprint", true);
        INSTANT_FOOD_HEAL = BUILDER
                .comment("Eating food restores health directly like classic Alpha.")
                .define("instantFoodHeal", true);
        BUILDER.pop();

        BUILDER.push("anomalies");
        ENABLE_STRUCTURES = BUILDER
                .comment("Spawn rare liminal Alpha anomaly structures as players explore.")
                .define("enableStructures", true);
        STRUCTURE_CHANCE_ONE_IN = BUILDER
                .comment("Chance (1 in N) to attempt spawning an anomaly structure every ~30s while moving.")
                .defineInRange("structureChanceOneIn", 4, 1, 50);
        ENABLE_EVENTS = BUILDER
                .comment("Enable rare psychological horror events.")
                .define("enableEvents", true);
        WRITE_DESKTOP_LOGS = BUILDER
                .comment("Save plain-text lore notes (Day1.log ... CORRUPTED.log) into Desktop/AlphaEcho_Logs/ as events unfold.")
                .define("writeDesktopLogs", true);
        ENABLE_WORLD_DECAY = BUILDER
                .comment("Gradually corrupt terrain, wither leaves, and open glitches if the player fails to purge the cache in time.")
                .define("enableWorldDecay", true);
        DECAY_MINUTES_TO_COLLAPSE = BUILDER
                .comment("Minutes of active play before the cache reaches full collapse (Stage 4).")
                .defineInRange("decayMinutesToCollapse", 35, 2, 240);
        MIN_EVENT_INTERVAL_SECONDS = BUILDER
                .comment("Minimum seconds between anomaly events.")
                .defineInRange("minEventIntervalSeconds", 95, 15, 1800);
        MAX_EVENT_INTERVAL_SECONDS = BUILDER
                .comment("Maximum seconds between anomaly events.")
                .defineInRange("maxEventIntervalSeconds", 240, 30, 3600);
        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    private AlphaEchoConfig() {}
}
