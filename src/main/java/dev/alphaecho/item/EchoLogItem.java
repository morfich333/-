package dev.alphaecho.item;

import dev.alphaecho.network.AlphaNetwork;
import dev.alphaecho.network.EchoPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Старая кассета с записью Игрока-04.
 * При ПКМ открывает экран терминала и сохраняет соответствующий .log-файл в Desktop/AlphaEcho_Logs/.
 */
public class EchoLogItem extends Item {
    public static final String KEY_LOG_INDEX = "LogIndex";

    public EchoLogItem(Properties props) {
        super(props);
    }

    public static ItemStack withIndex(Item item, int idx) {
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTag().putInt(KEY_LOG_INDEX, Math.max(0, Math.min(7, idx)));
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int idx = stack.hasTag() ? stack.getTag().getInt(KEY_LOG_INDEX) : 0;
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            AlphaNetwork.send(sp, new EchoPacket(EchoPacket.Kind.OPEN_LOG, idx, 0));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int idx = stack.hasTag() ? stack.getTag().getInt(KEY_LOG_INDEX) : 0;
        String label = switch (idx) {
            case 0 -> "Day1.log";
            case 1 -> "Day2.log";
            case 2 -> "Day3.log";
            case 3 -> "Day4.log";
            case 4 -> "Day5.log";
            case 5 -> "Day6.log";
            case 6 -> "Day7.log";
            default -> "CORRUPTED.log";
        };
        tooltip.add(Component.literal("Запись: " + label).withStyle(ChatFormatting.DARK_GREEN));
        tooltip.add(Component.translatable("item.alphaecho.echo_log.desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
