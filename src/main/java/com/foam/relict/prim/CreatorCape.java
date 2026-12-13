package com.foam.relict.prim;

import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid="relict")
public record CreatorCape(UUID owner,boolean enabled) implements CustomPacketPayload {
    private static final Type<CreatorCape> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("relict","creator_cape"));
    public static Consumer<CreatorCape> receive=p->{};
    @Override public Type<CreatorCape> type(){return TYPE;}
    public static void register(RegisterPayloadHandlersEvent e){
        e.registrar("1").playToClient(TYPE,StreamCodec.composite(UUIDUtil.STREAM_CODEC,CreatorCape::owner,
                ByteBufCodecs.BOOL,CreatorCape::enabled,CreatorCape::new),(p,c)->c.enqueueWork(()->receive.accept(p)));
    }
    private static CreatorCape state(ServerPlayer player){return new CreatorCape(player.getUUID(),ManorKeeper.wearing(player));}
    public static void sync(ServerPlayer p){
        if(p.connection.hasChannel(TYPE))PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,state(p));
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&p.connection.hasChannel(TYPE))PacketDistributor.sendToPlayer(p,state(p));
    }
    @SubscribeEvent public static void tracking(PlayerEvent.StartTracking e){
        if(e.getEntity() instanceof ServerPlayer viewer && viewer.connection.hasChannel(TYPE) && e.getTarget() instanceof ServerPlayer p)
            PacketDistributor.sendToPlayer(viewer,state(p));
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){
        if(e.getEntity() instanceof ServerPlayer p)sync(p);
    }
}
