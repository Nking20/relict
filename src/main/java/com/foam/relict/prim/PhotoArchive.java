package com.foam.relict.prim;

import com.foam.relict.april.AprilConfig;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;
import java.util.zip.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Only the sequence is SavedData. Individual prints are immutable and shared by copies. */
public final class PhotoArchive extends SavedData {
    public static final int WIDTH=256,HEIGHT=144,SQUARE_WIDTH=256,SQUARE_HEIGHT=256;
    public static final int SIZE=WIDTH*HEIGHT*2,STANDARD_SIZE=SIZE*4;
    public static final int SQUARE_SIZE=SQUARE_WIDTH*SQUARE_HEIGHT*2,SQUARE_STANDARD_SIZE=SQUARE_SIZE*4;
    public static final int PART=SIZE/3,MAX_SIZE=SQUARE_STANDARD_SIZE;
    public static final UUID LOCAL_ONLY=new UUID(0,0);
    public static Consumer<ItemStack> open=s->{};
    public static Consumer<Image> receive=p->{};
    private static final Map<ServerPlayer,Session> sessions=new WeakHashMap<>();
    private int next;
    private PhotoArchive(int next){this.next=next;}
    public static boolean validSize(int size){return size==SIZE||size==STANDARD_SIZE||size==SQUARE_SIZE||size==SQUARE_STANDARD_SIZE;}
    public static int widthForSize(int size){
        return size==STANDARD_SIZE?WIDTH*2:size==SQUARE_SIZE?SQUARE_WIDTH:size==SQUARE_STANDARD_SIZE?SQUARE_WIDTH*2:WIDTH;
    }
    public static int heightForSize(int size){
        return size==STANDARD_SIZE?HEIGHT*2:size==SQUARE_SIZE?SQUARE_HEIGHT:size==SQUARE_STANDARD_SIZE?SQUARE_HEIGHT*2:HEIGHT;
    }
    public static int metadataWidth(CompoundTag tag){return tag.getInt("Width")>0?tag.getInt("Width"):WIDTH;}
    public static int metadataHeight(CompoundTag tag){return tag.getInt("Height")>0?tag.getInt("Height"):HEIGHT;}
    public static int successor(int n){return n>=99999999?1:n+1;}
    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider provider){tag.putInt("Next",next);return tag;}
    private String issue(){
        String number=String.format(Locale.ROOT,"%08d",next);
        next=successor(next);setDirty();return number;
    }
    public static final class Print extends Item {
        public Print(){super(new Properties().stacksTo(1));}
        @Override public Component getName(ItemStack stack){
            String number=metadata(stack).getString("Number");
            return number.isEmpty()?super.getName(stack):Component.translatable("item.relict.photograph.number",number);
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            var stack=player.getItemInHand(hand);
            if(level.isClientSide)open.accept(stack.copy());
            return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        }
    }
    public static CompoundTag metadata(ItemStack stack){
        return stack.is(PrimContent.PHOTOGRAPH.get())?stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag():new CompoundTag();
    }
    private static boolean matches(ItemStack stack,UUID id){
        var tag=metadata(stack);
        return tag.hasUUID("Print")&&tag.getUUID("Print").equals(id);
    }
    private static final class Session {
        UUID ticket;
        CompoundTag info;
        long expires,available,readAt;
        int offset,size;
        byte[] buffer;
    }
    private static boolean enabled(){return AprilConfig.SPEC.isLoaded()&&AprilConfig.CAMERA_PRINTS.get();}
    public static UUID begin(ServerPlayer player,PeCameraEntity camera){
        if(!enabled()||!player.isAlive()||player.level()!=camera.level()||player.distanceToSqr(camera)>64*64)return LOCAL_ONLY;
        var session=sessions.computeIfAbsent(player,k->new Session());
        long now=player.level().getGameTime();
        if(now<session.available)return LOCAL_ONLY;
        session.available=now+60;session.expires=now+400;
        int width=camera.standardPhoto?512:256;
        int height=(camera.squarePhoto?256:144)*(camera.standardPhoto?2:1);
        session.ticket=UUID.randomUUID();session.size=width*height*2;session.offset=0;session.buffer=null;
        var tag=session.info=new CompoundTag();
        tag.putInt("Width",width);tag.putInt("Height",height);
        var level=player.serverLevel();var pos=camera.blockPosition();
        tag.putString("World",level.dimension().location().toString());
        tag.putString("Biome",level.getBiome(pos).unwrapKey().map(k->k.location().toLanguageKey("biome")).orElse(""));
        tag.putString("Location",pos.getX()+", "+pos.getY()+", "+pos.getZ());
        tag.putString("Date",LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        tag.putString("Author",player.getGameProfile().getName());tag.putLong("Ticks",level.getDayTime());
        return session.ticket;
    }
    private static Path path(ServerPlayer player,UUID id){
        return player.server.getWorldPath(LevelResource.ROOT).resolve("relict/photos").resolve(id+".rgb.gz");
    }
    public static void upload(ServerPlayer player,Part part){
        var s=sessions.get(player);
        if(s==null||!part.id.equals(s.ticket)||part.bytes.length==0||part.bytes.length>PART||part.order!=s.offset/PART||!enabled()
                ||player.level().getGameTime()>s.expires||!player.isAlive()
                ||!player.level().dimension().location().toString().equals(s.info.getString("World"))
                ||s.offset+part.bytes.length>s.size
                ||s.offset+part.bytes.length<s.size&&part.bytes.length!=PART)return;
        if(s.offset==0)s.buffer=new byte[s.size];
        System.arraycopy(part.bytes,0,s.buffer,s.offset,part.bytes.length);
        s.offset+=part.bytes.length;
        if(s.offset!=s.size)return;
        s.ticket=null;
        var id=UUID.randomUUID();var file=path(player,id);
        try{
            Files.createDirectories(file.getParent());
            try(var out=new GZIPOutputStream(Files.newOutputStream(file,StandardOpenOption.CREATE_NEW))){out.write(s.buffer);}
        }catch(IOException e){
            LogUtils.getLogger().warn("Cannot save camera print {}",id,e);
            player.displayClientMessage(Component.translatable("message.relict.photo.failed"),true);return;
        }finally{s.buffer=null;}
        var archive=player.server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(
                ()->new PhotoArchive(player.getRandom().nextInt(1000000)*100+1),
                (t,p)->new PhotoArchive(Math.clamp(t.getInt("Next"),1,99999999))),"relict_photo_index");
        s.info.putUUID("Print",id);s.info.putString("Number",archive.issue());
        var stack=new ItemStack(PrimContent.PHOTOGRAPH.get());
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(s.info));
        if(!player.addItem(stack))player.drop(stack,false);
    }
    private static void fetch(ServerPlayer player,Fetch p){
        var s=sessions.computeIfAbsent(player,k->new Session());
        long now=player.level().getGameTime();
        if(now<s.readAt)return;
        s.readAt=now+2;
        if(p.frame<0){
            if(!matches(player.getMainHandItem(),p.id)&&!matches(player.getOffhandItem(),p.id))return;
        }else if(!(player.level().getEntity(p.frame) instanceof ItemFrame f)||f.distanceToSqr(player)>64*64||!matches(f.getItem(),p.id))return;
        byte[] data;
        try(var in=new GZIPInputStream(Files.newInputStream(path(player,p.id)))){
            data=in.readNBytes(MAX_SIZE+1);
            if(!validSize(data.length))data=new byte[0];
        }catch(IOException missing){data=new byte[0];}
        PacketDistributor.sendToPlayer(player,new Image(p.id,data));
    }
    private static <P extends CustomPacketPayload> CustomPacketPayload.Type<P> type(String name){
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("relict",name));
    }
    public record Part(UUID id,int order,byte[] bytes) implements CustomPacketPayload {
        static final Type<Part> TYPE=PhotoArchive.type("print_part");
        @Override public Type<?> type(){return TYPE;}
    }
    public record Image(UUID id,byte[] bytes) implements CustomPacketPayload {
        static final Type<Image> TYPE=PhotoArchive.type("print_image");
        @Override public Type<?> type(){return TYPE;}
    }
    public record Fetch(UUID id,int frame) implements CustomPacketPayload {
        static final Type<Fetch> TYPE=PhotoArchive.type("print_fetch");
        @Override public Type<?> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){
        var r=event.registrar("3");
        r.playToServer(Part.TYPE,StreamCodec.of((b,p)->{b.writeUUID(p.id);b.writeByte(p.order);b.writeByteArray(p.bytes);},
                b->new Part(b.readUUID(),b.readUnsignedByte(),b.readByteArray(PART))),
                (p,c)->c.enqueueWork(()->upload((ServerPlayer)c.player(),p)));
        r.playToServer(Fetch.TYPE,StreamCodec.of((b,p)->{b.writeUUID(p.id);b.writeInt(p.frame);},
                b->new Fetch(b.readUUID(),b.readInt())),(p,c)->c.enqueueWork(()->fetch((ServerPlayer)c.player(),p)));
        r.playToClient(Image.TYPE,StreamCodec.of((b,p)->{b.writeUUID(p.id);b.writeByteArray(p.bytes);},
                b->new Image(b.readUUID(),b.readByteArray(MAX_SIZE))),(p,c)->c.enqueueWork(()->receive.accept(p)));
    }
}
