package dev.alphaecho.event;

import dev.alphaecho.AlphaEchoConfig;
import dev.alphaecho.AlphaEchoMod;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Классические механики в духе Minecraft Alpha:
 * - отключение спринта (медленное, напряжённое исследование);
 * - прямое лечение здоровьем от еды.
 */
@Mod.EventBusSubscriber(modid = AlphaEchoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AlphaMechanicsHandler {
    private AlphaMechanicsHandler() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (AlphaEchoConfig.DISABLE_SPRINT.get() && !player.isCreative() && !player.isSpectator()) {
            if (player.isSprinting()) {
                player.setSprinting(false);
            }
        }
        if (AlphaEchoConfig.INSTANT_FOOD_HEAL.get() && !player.level().isClientSide && player.tickCount % 40 == 0) {
            // Держим голод комфортным, чтобы еда оставалась именно альфа-лечением (игрок всегда может поесть при уроне)
            if (player.getHealth() < player.getMaxHealth() && player.getFoodData().getFoodLevel() >= 19) {
                player.getFoodData().setFoodLevel(18);
            } else if (player.getFoodData().getFoodLevel() < 12) {
                player.getFoodData().setFoodLevel(12);
            }
        }
    }

    @SubscribeEvent
    public static void onFinishUsingItem(LivingEntityUseItemEvent.Finish event) {
        if (!AlphaEchoConfig.INSTANT_FOOD_HEAL.get()) return;
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) return;
        ItemStack stack = event.getItem();
        FoodProperties food = stack.getFoodProperties(player);
        if (food != null) {
            float heal = Math.max(2.0f, food.getNutrition() * 1.0f);
            player.heal(heal);
        }
    }
}
