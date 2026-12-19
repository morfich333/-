package dev.alphaecho.registry;

import dev.alphaecho.AlphaEchoMod;
import dev.alphaecho.item.EchoLogItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, AlphaEchoMod.MOD_ID);

    public static final RegistryObject<Item> ALPHA_BRICK = ITEMS.register("alpha_brick",
            () -> new BlockItem(ModBlocks.ALPHA_BRICK.get(), new Item.Properties()));
    public static final RegistryObject<Item> ALPHA_COBBLE = ITEMS.register("alpha_cobble",
            () -> new BlockItem(ModBlocks.ALPHA_COBBLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ALPHA_PLANKS = ITEMS.register("alpha_planks",
            () -> new BlockItem(ModBlocks.ALPHA_PLANKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_STONE = ITEMS.register("corrupted_stone",
            () -> new BlockItem(ModBlocks.CORRUPTED_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> STATIC_BLOCK = ITEMS.register("static_block",
            () -> new BlockItem(ModBlocks.STATIC_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<Item> ECHO_LOG = ITEMS.register("echo_log",
            () -> new EchoLogItem(new Item.Properties().stacksTo(1)));

    private ModItems() {}
}
