package dev.alphaecho.network;

import dev.alphaecho.AlphaEchoMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class AlphaNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AlphaEchoMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private static int id = 0;

    private AlphaNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(id++, EchoPacket.class, EchoPacket::encode, EchoPacket::decode, EchoPacket::handle);
    }

    public static void send(ServerPlayer player, EchoPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
