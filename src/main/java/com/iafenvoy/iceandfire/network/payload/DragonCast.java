package com.iafenvoy.iceandfire.network.payload;

import com.iafenvoy.iceandfire.IceAndFire;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Server-picked contact point. No client-derived target, hit or block mutation. */
public record DragonCast(int actor, int kind, int stage, int action, Vec3 point) implements CustomPacketPayload {
    public static final int BEAM=0, LAND=1, SKY=2;
    public static final Type<DragonCast> ID = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID,"dragon_cast"));
    public static final StreamCodec<ByteBuf,DragonCast> CODEC = StreamCodec.of((buf,p)-> {
        buf.writeInt(p.actor).writeByte(p.kind).writeByte(p.stage).writeByte(p.action)
                .writeDouble(p.point.x).writeDouble(p.point.y).writeDouble(p.point.z);
    },buf -> new DragonCast(buf.readInt(),buf.readUnsignedByte(),buf.readUnsignedByte(),buf.readUnsignedByte(),
            new Vec3(buf.readDouble(),buf.readDouble(),buf.readDouble())));
    @Override public Type<DragonCast> type(){return ID;}
}
