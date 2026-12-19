package dev.alphaecho.registry;

import dev.alphaecho.AlphaEchoMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AlphaEchoMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> ALPHA_TAB = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.alphaecho.main"))
                    .icon(() -> new ItemStack(ModItems.STATIC_BLOCK.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.ALPHA_BRICK.get());
                        output.accept(ModItems.ALPHA_COBBLE.get());
                        output.accept(ModItems.ALPHA_PLANKS.get());
                        output.accept(ModItems.CORRUPTED_STONE.get());
                        output.accept(ModItems.STATIC_BLOCK.get());
                        output.accept(ModItems.ECHO_LOG.get());
                    })
                    .build());

    private ModTabs() {}
}
