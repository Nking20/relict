package com.foam.relict.prim;

import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Zero ticket means local screenshot only. */
public record CameraCapturePayload(int entityId,UUID entityUuid,UUID ticket,boolean highResolution,boolean square) implements CustomPacketPayload {
    public static final Type<CameraCapturePayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("relict","camera_capture"));
    public static final StreamCodec<RegistryFriendlyByteBuf,CameraCapturePayload> CODEC=StreamCodec.of(
            (buf,p)->{buf.writeVarInt(p.entityId());buf.writeUUID(p.entityUuid());buf.writeUUID(p.ticket());buf.writeBoolean(p.highResolution());buf.writeBoolean(p.square());},
            buf->new CameraCapturePayload(buf.readVarInt(),buf.readUUID(),buf.readUUID(),buf.readBoolean(),buf.readBoolean()));
    // Installed only on Dist.CLIENT: the common/server class has no client-class linkage.
    public static volatile Consumer<CameraCapturePayload> clientHandler=payload->{};
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    public static Consumer<UUID> arm=id->{};
    public static void register(RegisterPayloadHandlersEvent e){e.registrar("4").playToClient(TYPE,CODEC,(payload,ctx)->ctx.enqueueWork(()->clientHandler.accept(payload)));}
}
