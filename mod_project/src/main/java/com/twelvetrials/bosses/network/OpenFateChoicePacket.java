package com.twelvetrials.bosses.network;

import com.twelvetrials.bosses.client.ClientScreenHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 服务端 -> 客户端：弹出击败 Boss 后的「吞噬 vs 净化」残骸抉择弹窗。
 */
public class OpenFateChoicePacket {
    public final int bossBit;

    public OpenFateChoicePacket(int bossBit) {
        this.bossBit = bossBit;
    }

    public static void encode(OpenFateChoicePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.bossBit);
    }

    public static OpenFateChoicePacket decode(FriendlyByteBuf buf) {
        return new OpenFateChoicePacket(buf.readVarInt());
    }

    public static void handle(OpenFateChoicePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientScreenHelper.openFateChoice(msg.bossBit)
        ));
        ctx.get().setPacketHandled(true);
    }
}
