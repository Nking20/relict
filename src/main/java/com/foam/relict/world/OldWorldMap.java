package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModItems;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class OldWorldMap extends Item {
    public static final int SIZE=128, SCALE=32, WIDTH=SIZE*SCALE;
    private static final int MAX_MARKS=96;
    public static final int MAX_NAME=32;
    private static final Set<String> PUBLIC=Set.of("old_village","notch_manor","brick_pyramid","old_desert_temple",
            "classic_jungle_temple","old_stone_tower","lumber_mill","rail_depot","coast_light","moai","dolmen",
            "sphinx","shadow_lodge","human_manor","human_hamlet","human_mining_house","gobekli_tepe",
            "sun_gate","stonehenge","obelisk","tiwanaku_sun_gate");
    public static Consumer<View> receiver=view->{};
    public OldWorldMap(Properties properties){super(properties);}

    public static int origin(int coordinate){return Math.floorDiv(coordinate,WIDTH)*WIDTH;}
    private static int pixel(int base,int position){return Math.floorDiv(position-base,SCALE);}

    private static Data sheet(ServerPlayer player,ItemStack stack,boolean create){
        if(!stack.is(ModItems.OLD_WORLD_MAP.get()))return null;
        UUID id=surveyId(stack);
        var storage=player.server.overworld().getDataStorage();
        if(id!=null)return storage.get(new SavedData.Factory<>(()->new Data(0,0),Data::load),"relict_survey_"+id);
        if(!create||!player.serverLevel().dimension().equals(OldWorldKeys.OLD_WORLD))return null;
        id=UUID.randomUUID();
        var idForTag=id;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.putUUID("Survey",idForTag));
        var data=new Data(origin(player.getBlockX()),origin(player.getBlockZ()));
        storage.set("relict_survey_"+id,data);
        data.setDirty();
        return data;
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(player instanceof ServerPlayer server){
            var data=sheet(server,stack,true);
            if(data==null){
                player.displayClientMessage(Component.translatable("message.relict.survey.unbound"),true);
                return InteractionResultHolder.fail(stack);
            }
            if(player.getCooldowns().isOnCooldown(this))return InteractionResultHolder.fail(stack);
            player.getCooldowns().addCooldown(this,10);
            var spare=player.getOffhandItem();
            if(hand==InteractionHand.MAIN_HAND&&player.isShiftKeyDown()&&spare.is(this)
                    &&!spare.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().hasUUID("Survey")){
                var copy=stack.copyWithCount(1);
                spare.shrink(1);
                if(spare.isEmpty())player.setItemInHand(InteractionHand.OFF_HAND,copy);
                else if(!player.addItem(copy))player.drop(copy,false);
                return InteractionResultHolder.consume(stack);
            }
            sendView(server,stack,data,true);
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }

    private static UUID surveyId(ItemStack stack){
        if(!stack.is(ModItems.OLD_WORLD_MAP.get()))return null;
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        return tag.hasUUID("Survey")?tag.getUUID("Survey"):null;
    }

    private static void sendView(ServerPlayer player,ItemStack stack,Data data,boolean opening){
        boolean here=player.serverLevel().dimension().equals(OldWorldKeys.OLD_WORLD);
        if(opening&&here)data.survey(player);
        var custom=stack.get(DataComponents.CUSTOM_NAME);
        PacketDistributor.sendToPlayer(player,new View(surveyId(stack),opening,custom==null?"":custom.getString(),data.x,data.z,
                here?pixel(data.x,player.getBlockX()):Integer.MIN_VALUE,
                here?pixel(data.z,player.getBlockZ()):Integer.MIN_VALUE,data.colors.clone(),List.copyOf(data.marks)));
    }

    @Override public void inventoryTick(ItemStack stack,Level level,Entity entity,int slot,boolean selected){
        if(entity instanceof ServerPlayer player&&level.dimension().equals(OldWorldKeys.OLD_WORLD)
                &&(selected||player.getOffhandItem()==stack)&&player.tickCount%40==0){
            var data=sheet(player,stack,false);
            if(data!=null)data.survey(player);
        }
    }

    public static void markGate(ServerPlayer player,ServerLevel level,BlockPos album){
        if(!level.dimension().equals(OldWorldKeys.OLD_WORLD))return;
        // Inventory and offhand only; don't mark maps the player did not actually carry.
        for(int i=0;i<player.getInventory().getContainerSize();i++){
            var data=sheet(player,player.getInventory().getItem(i),false);
            if(data!=null)data.mark(album,"album");
        }
    }

    public record Mark(int x,int z,String kind,String name,int exactX,int exactZ){
        public Mark(int x,int z,String kind){this(x,z,kind,"",x*SCALE,z*SCALE);}
    }
    static String cleanName(String raw){
        var clean=new StringBuilder();
        raw.codePoints().filter(c->!Character.isISOControl(c)&&Character.getType(c)!=Character.FORMAT&&c!=0xa7)
                .limit(MAX_NAME).forEach(clean::appendCodePoint);
        var value=clean.toString().strip();
        int end=Math.min(value.length(),MAX_NAME);
        if(end<value.length()&&Character.isHighSurrogate(value.charAt(end-1)))end--;
        return value.substring(0,end);
    }
    static final class Data extends SavedData{
        final int x,z;
        byte[] colors=new byte[SIZE*SIZE];
        final List<Mark> marks=new ArrayList<>();
        Data(int x,int z){this.x=x;this.z=z;}
        boolean contains(int x,int z){return x>=0&&z>=0&&x<SIZE&&z<SIZE;}
        void mark(BlockPos at,String kind){
            int px=pixel(x,at.getX()),pz=pixel(z,at.getZ());
            if(!contains(px,pz)||marks.size()>=MAX_MARKS)return;
            var entry=new Mark(px,pz,kind,"",at.getX()-x,at.getZ()-z);
            if(marks.stream().anyMatch(m->m.exactX==entry.exactX&&m.exactZ==entry.exactZ&&m.kind.equals(kind)))return;
            marks.add(entry);setDirty();
        }
        boolean editAlbum(int x,int z,boolean delete,String raw){
            if(!contains(Math.floorDiv(x,SCALE),Math.floorDiv(z,SCALE)))return false;
            for(int i=0;i<marks.size();i++){
                var mark=marks.get(i);
                if(mark.exactX!=x||mark.exactZ!=z||!mark.kind.equals("album"))continue;
                if(delete)marks.remove(i);
                else marks.set(i,new Mark(mark.x,mark.z,"album",cleanName(raw),x,z));
                setDirty();
                return true;
            }
            return false;
        }
        void survey(ServerPlayer player){
            var level=player.serverLevel();var chunks=level.getChunkSource();
            int px=pixel(x,player.getBlockX()),pz=pixel(z,player.getBlockZ());
            for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++){
                int cellX=px+dx,cellZ=pz+dz;
                if(!contains(cellX,cellZ))continue;
                int bx=x+cellX*SCALE+SCALE/2,bz=z+cellZ*SCALE+SCALE/2;
                var chunk=chunks.getChunkNow(bx>>4,bz>>4);
                if(chunk==null)continue;
                var at=new BlockPos(bx,chunk.getHeight(Heightmap.Types.WORLD_SURFACE,bx&15,bz&15),bz);
                var biome=chunk.getNoiseBiome(bx>>2,at.getY()>>2,bz>>2);
                String path=biome.unwrapKey().map(k->k.location().getPath()).orElse("");
                byte color=(byte)(path.contains("ocean")||path.contains("river")?1:path.contains("desert")?2:
                        path.contains("snow")?3:path.contains("forest")||path.contains("jungle")||path.contains("woods")?4:
                        path.contains("eternal_night")||path.contains("endless_night")?5:path.contains("mountain")?6:7);
                int index=cellX+cellZ*SIZE;
                if(colors[index]!=color){colors[index]=color;setDirty();}
            }
            var structures=level.registryAccess().registryOrThrow(Registries.STRUCTURE);
            int cx=player.getBlockX()>>4,cz=player.getBlockZ()>>4;
            for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++){
                var chunk=chunks.getChunkNow(cx+dx,cz+dz);
                if(chunk==null)continue;
                chunk.getAllStarts().forEach((s,start)->{
                    var key=structures.getKey(s);
                    if(key!=null&&key.getNamespace().equals(RelictMod.MODID)&&PUBLIC.contains(key.getPath())&&start.isValid())
                        mark(start.getBoundingBox().getCenter(),key.getPath());
                });
            }
        }
        @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider ignored){
            tag.putInt("X",x);tag.putInt("Z",z);tag.putByteArray("Colors",colors);
            var list=new net.minecraft.nbt.ListTag();
            for(var mark:marks){
                var n=new CompoundTag();n.putInt("X",mark.x);n.putInt("Z",mark.z);n.putInt("ExactX",mark.exactX);n.putInt("ExactZ",mark.exactZ);n.putString("Kind",mark.kind);if(!mark.name.isEmpty())n.putString("Name",mark.name);list.add(n);
            }
            tag.put("Marks",list);return tag;
        }
        static Data load(CompoundTag tag,HolderLookup.Provider ignored){
            var data=new Data(tag.getInt("X"),tag.getInt("Z"));
            var colors=tag.getByteArray("Colors");
            if(colors.length==SIZE*SIZE)data.colors=colors;
            var list=tag.getList("Marks",10);
            for(int n=0;n<Math.min(MAX_MARKS,list.size());n++){
                var m=list.getCompound(n);int x=m.getInt("X"),z=m.getInt("Z");String k=m.getString("Kind");
                int ex=m.contains("ExactX")?m.getInt("ExactX"):x*SCALE,ez=m.contains("ExactZ")?m.getInt("ExactZ"):z*SCALE;
                if(data.contains(x,z)&&Math.floorDiv(ex,SCALE)==x&&Math.floorDiv(ez,SCALE)==z&&(k.equals("album")||PUBLIC.contains(k)))data.marks.add(new Mark(x,z,k,k.equals("album")?cleanName(m.getString("Name")):"",ex,ez));
            }
            return data;
        }
    }

    public record View(UUID id,boolean opening,String title,int x,int z,int playerX,int playerZ,byte[] colors,List<Mark> marks) implements CustomPacketPayload{
        private static final Type<View> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"survey_view"));
        public View{title=title.length()>256?title.substring(0,256):title;}
        private static final StreamCodec<RegistryFriendlyByteBuf,View> CODEC=StreamCodec.of((b,v)->{
            b.writeUUID(v.id);b.writeBoolean(v.opening);b.writeUtf(v.title,256);b.writeInt(v.x);b.writeInt(v.z);b.writeInt(v.playerX);b.writeInt(v.playerZ);
            b.writeByteArray(v.colors);b.writeVarInt(v.marks.size());
            for(var m:v.marks){b.writeShort(m.exactX);b.writeShort(m.exactZ);b.writeUtf(m.kind,48);b.writeUtf(m.name,MAX_NAME);}
        },b->{
            var id=b.readUUID();boolean opening=b.readBoolean();var title=b.readUtf(256);int x=b.readInt(),z=b.readInt(),px=b.readInt(),pz=b.readInt();var colors=b.readByteArray(SIZE*SIZE);
            if(colors.length!=SIZE*SIZE)throw new IllegalArgumentException("Invalid map size");
            int size=b.readVarInt();
            if(size<0||size>MAX_MARKS)throw new IllegalArgumentException("Too many map landmarks");
            var marks=new ArrayList<Mark>(size);
            for(int i=0;i<size;i++){
                int ex=b.readUnsignedShort(),ez=b.readUnsignedShort();var kind=b.readUtf(48);var name=b.readUtf(MAX_NAME);
                if(ex<WIDTH&&ez<WIDTH&&(kind.equals("album")||PUBLIC.contains(kind)))marks.add(new Mark(ex/SCALE,ez/SCALE,kind,name,ex,ez));
            }
            return new View(id,opening,title,x,z,px,pz,colors,marks);
        });
        @Override public Type<View> type(){return TYPE;}
    }
    public record Edit(UUID id,int x,int z,boolean delete,String name) implements CustomPacketPayload{
        private static final Type<Edit> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"survey_edit"));
        private static final StreamCodec<RegistryFriendlyByteBuf,Edit> CODEC=StreamCodec.of((b,e)->{
            b.writeUUID(e.id);b.writeShort(e.x);b.writeShort(e.z);b.writeBoolean(e.delete);b.writeUtf(e.name,MAX_NAME);
        },b->new Edit(b.readUUID(),b.readUnsignedShort(),b.readUnsignedShort(),b.readBoolean(),b.readUtf(MAX_NAME)));
        @Override public Type<Edit> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("3").playToClient(View.TYPE,View.CODEC,(view,ctx)->ctx.enqueueWork(()->receiver.accept(view)))
                .playToServer(Edit.TYPE,Edit.CODEC,(edit,ctx)->ctx.enqueueWork(()->{
                    if(!(ctx.player() instanceof ServerPlayer player))return;
                    var stack=player.getMainHandItem();
                    if(!edit.id.equals(surveyId(stack)))stack=player.getOffhandItem();
                    if(!edit.id.equals(surveyId(stack)))return;
                    var data=sheet(player,stack,false);
                    if(data!=null&&data.editAlbum(edit.x,edit.z,edit.delete,edit.name))sendView(player,stack,data,false);
                }));
    }
}
