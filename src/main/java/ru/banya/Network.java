package ru.banya;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public class Network {
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Heat.TYPE, Heat.STREAM_CODEC,
                (heat, context) -> ClientHeat.update(heat.temperature(), heat.danger()));
    }

    public static void sendHeat(ServerPlayer player, int temperature, boolean danger) {
        PacketDistributor.sendToPlayer(player, new Heat(temperature, danger));
    }

    public record Heat(int temperature, boolean danger) implements CustomPacketPayload {
        public static final Type<Heat> TYPE = new Type<>(Banya.id("heat"));
        public static final StreamCodec<ByteBuf, Heat> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, Heat::temperature,
                ByteBufCodecs.BOOL, Heat::danger,
                Heat::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
