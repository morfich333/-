package dev.alphaecho.network;

import dev.alphaecho.client.AlphaClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Пакет визуального/звукового хоррор-события с сервера на клиент.
 */
public record EchoPacket(Kind kind, int durationTicks, int phase, double x, double y, double z) {
    public enum Kind {
        FOG_CLOSE,
        ASH_SKY,
        BLOOD_HORIZON,
        STATIC_GLITCH,
        WATCHER_SILHOUETTE,
        SMILE_STARE,
        PHANTOM_STEPS,
        DISTANT_HUM,
        PHASE_SYNC,
        OPEN_LOG,
        WRITE_LOG,
        WRITE_ARCHIVE,
        PURGE_ENDING,
        DECAY_SYNC,
        COLLAPSE_PULSE
    }

    public EchoPacket(Kind kind, int durationTicks, int phase) {
        this(kind, durationTicks, phase, 0.0, 0.0, 0.0);
    }

    public static void encode(EchoPacket pkt, FriendlyByteBuf buf) {
        buf.writeEnum(pkt.kind);
        buf.writeVarInt(pkt.durationTicks);
        buf.writeVarInt(pkt.phase);
        buf.writeDouble(pkt.x);
        buf.writeDouble(pkt.y);
        buf.writeDouble(pkt.z);
    }

    public static EchoPacket decode(FriendlyByteBuf buf) {
        return new EchoPacket(
                buf.readEnum(Kind.class),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble()
        );
    }

    public static void handle(EchoPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AlphaClientState.applyPacket(pkt)));
        ctx.setPacketHandled(true);
    }
}
