package com.foam.relict.world;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_playtest_fixes")
@PrefixGameTestTemplate(false)
public final class OldWorldSurveyGameTest {
    @GameTest(template="survival_update")
    public static void surveyRoundTripAndBounds(GameTestHelper t){
        for(int at:new int[]{-4097,-1,0,3899}){
            int corner=OldWorldMap.origin(at);
            var survey=new OldWorldMap.Data(corner,corner);
            t.assertTrue(corner+512==at&&survey.pixel(corner,at)==64,"New maps center seamlessly across zero");
            survey.mark(new BlockPos(corner+1023,60,corner+17),"album");
            survey.mark(new BlockPos(corner+1024,60,corner+17),"album");
            var reload=OldWorldMap.Data.load(survey.save(new CompoundTag(),t.getLevel().registryAccess()),t.getLevel().registryAccess());
            t.assertTrue(reload.x==corner&&reload.scale==8&&reload.marks.equals(survey.marks)
                    &&reload.marks.size()==1&&reload.marks.getFirst().x()==127,"New scale and exact map edges survive reload");
        }
        var previous=new OldWorldMap.Data(-1024,0,16);
        previous.mark(new BlockPos(-900,60,75),"album");
        previous.colors[257]=4;
        var previousReload=OldWorldMap.Data.load(previous.save(new CompoundTag(),t.getLevel().registryAccess()),t.getLevel().registryAccess());
        t.assertTrue(previousReload.scale==16&&previousReload.x==-1024&&previousReload.marks.equals(previous.marks)
                &&previousReload.colors[257]==4,"2048-block maps retain their existing survey");
        var occupied=new java.util.HashSet<Integer>();
        var first=OldWorldMap.Data.placePin(63,63,occupied);
        var second=OldWorldMap.Data.placePin(63,63,occupied);
        t.assertTrue(!java.util.Arrays.equals(first,second)
                &&Math.hypot(first[0]-second[0],first[1]-second[1])<=3,"Overlapping edge pins are separated within three pixels");
        var legacy=new OldWorldMap.Data(-4096,0,32);
        legacy.mark(new BlockPos(-3800,60,75),"album");
        legacy.colors[257]=4;
        var raw=legacy.save(new CompoundTag(),t.getLevel().registryAccess());
        raw.remove("Scale");
        raw.getList("Marks",10).getCompound(0).putString("Name","Old custom label");
        var migrated=OldWorldMap.Data.load(raw,t.getLevel().registryAccess());
        t.assertTrue(migrated.scale==32&&migrated.x==-4096&&migrated.marks.equals(legacy.marks)
                &&migrated.colors[257]==4&&migrated.marks.getFirst().exactX()==296,"Legacy range, pixels and exact landmark survive loading");
        t.assertTrue(!migrated.save(new CompoundTag(),t.getLevel().registryAccess()).getList("Marks",10).getCompound(0).contains("Name"),"Legacy labels are not retained");
        t.succeed();
    }
    @GameTest(template="survival_update")
    public static void vanillaDisplayMigratesLegacyFrameAndOffhand(GameTestHelper t){
        var player=t.makeMockServerPlayerInLevel();
        var id=java.util.UUID.randomUUID();
        var legacy=new net.minecraft.world.item.ItemStack(com.foam.relict.registry.ModItems.OLD_WORLD_MAP.get());
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,legacy,n->n.putUUID("Survey",id));
        var data=new OldWorldMap.Data(-4096,0,32);
        data.mark(new BlockPos(-4000,70,64),"moai");
        var names=java.util.List.of("stonehenge","sphinx","obelisk","tiwanaku_sun_gate","human_manor","old_village","classic_jungle_temple","human_mining_house","rail_depot","old_stone_tower","album");
        for(int i=0;i<names.size();i++)data.mark(new BlockPos(-3980+i*33,70,64),names.get(i));
        data.colors[257]=4;
        player.server.overworld().getDataStorage().set("relict_survey_"+id,data);
        var frame=new net.minecraft.world.entity.decoration.ItemFrame(t.getLevel(),t.absolutePos(new BlockPos(1,2,1)),net.minecraft.core.Direction.NORTH);
        frame.setItem(legacy,false);
        OldWorldMap.onFrameJoin(new net.neoforged.neoforge.event.entity.EntityJoinLevelEvent(frame,t.getLevel()));
        var framed=frame.getItem();
        var mapId=frame.getFramedMapId(framed);
        t.assertTrue(mapId!=null&&frame.hasFramedMap(),"Legacy frames receive the vanilla map ID");
        var projected=net.minecraft.world.item.MapItem.getSavedData(framed,t.getLevel());
        t.assertTrue(projected!=null&&projected.locked&&projected.colors[257]!=0
                &&projected.getDecorations().iterator().hasNext(),"Vanilla frame lookup sees biomes and map decorations");
        var pins=java.util.stream.StreamSupport.stream(projected.getDecorations().spliterator(),false).toList();
        t.assertTrue(pins.size()==names.size()+1&&pins.stream().allMatch(pin->pin.name().isEmpty())
                &&pins.stream().map(pin->pin.type().value().assetId()).distinct().count()==pins.size(),"Landmarks have distinct sprite IDs and no text");
        projected.tickCarriedBy(player,framed);
        t.assertTrue(projected.getUpdatePacket(mapId,player)!=null,"Vanilla frame tracking can distribute a map packet");
        var copy=legacy.copy();
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,copy);
        copy.getItem().inventoryTick(copy,t.getLevel(),player,40,false);
        t.assertTrue(mapId.equals(copy.get(net.minecraft.core.component.DataComponents.MAP_ID)),"Legacy offhand copies migrate to the same map ID");
        t.assertTrue(net.minecraft.world.item.MapItem.getSavedData(copy,t.getLevel())==projected,"Frame and offhand share display");
        var normal=net.minecraft.world.item.MapItem.create(t.getLevel(),0,0,(byte)0,true,false);
        t.assertTrue(net.minecraft.world.item.MapItem.getSavedData(normal,t.getLevel())!=projected
                &&!net.minecraft.world.item.MapItem.getSavedData(normal,t.getLevel()).locked,"Ordinary maps are independent and unlocked");
        var old=player.server.getLevel(OldWorldKeys.OLD_WORLD);
        player.teleportTo(old,-4000,80,64,0,0);
        player.tickCount=1;
        var held=copy.copy();
        var spare=copy.copy();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,held);
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,net.minecraft.world.item.ItemStack.EMPTY);
        int spareSlot=player.getInventory().selected==1?2:1;
        player.getInventory().setItem(spareSlot,spare);
        held.getItem().inventoryTick(held,old,player,player.getInventory().selected,true);
        spare.getItem().inventoryTick(spare,old,player,spareSlot,false);
        t.assertTrue(java.util.stream.StreamSupport.stream(projected.getDecorations().spliterator(),false)
                .anyMatch(mark->mark.type().equals(net.minecraft.world.level.saveddata.maps.MapDecorationTypes.PLAYER)),"An unselected copy preserves the held map's player decoration");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
        spare.getItem().inventoryTick(spare,old,player,spareSlot,false);
        t.assertTrue(java.util.stream.StreamSupport.stream(projected.getDecorations().spliterator(),false)
                .noneMatch(mark->mark.type().equals(net.minecraft.world.level.saveddata.maps.MapDecorationTypes.PLAYER)),"Putting away every copy clears the player decoration");
        player.server.getPlayerList().remove(player);
        t.succeed();
    }
    @GameTest(template="survival_update",timeoutTicks=200)
    public static void firstUseRevealsLoadedTerrainAndCenterStaysFixed(GameTestHelper t){
        var player=t.makeMockServerPlayerInLevel();
        var old=player.server.getLevel(OldWorldKeys.OLD_WORLD);
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        int x=-109, z=171;
        for(int cz=(z>>4)-1;cz<=(z>>4)+1;cz++)
            for(int cx=(x>>4)-1;cx<=(x>>4)+1;cx++)old.getChunk(cx,cz);
        old.getChunk((x+84)>>4,(z+84)>>4);
        old.getChunk((x+124)>>4,(z+124)>>4);
        player.teleportTo(old,x+.5,100,z+.5,0,0);
        var stack=new net.minecraft.world.item.ItemStack(com.foam.relict.registry.ModItems.OLD_WORLD_MAP.get());
        player.setItemInHand(hand,stack);
        stack.getItem().use(old,player,hand);
        var key=stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag().getUUID("Survey");
        var data=old.getServer().overworld().getDataStorage().get(
                new net.minecraft.world.level.saveddata.SavedData.Factory<>(()->new OldWorldMap.Data(0,0),OldWorldMap.Data::load),"relict_survey_"+key);
        int revealed=0;
        for(byte color:data.colors)if(color!=0)revealed++;
        t.assertTrue(data.x==x-512&&data.z==z-512&&data.scale==8&&revealed>=9,"First right-click centers and reveals the loaded surroundings");
        t.assertTrue(data.colors[74+74*128]!=0&&data.colors[79+79*128]==0,"Initial survey reveals a circle even when its square corners are loaded");
        t.assertTrue(data.colors[63+63*128]!=0&&data.colors[64+64*128]!=0,"Initial survey spans both sides of the center");
        int nextX=x+256;
        old.getChunk((nextX+8)>>4,(z+8)>>4);
        player.teleportTo(old,nextX+.5,100,z+.5,0,0);
        player.tickCount=40;
        stack.getItem().inventoryTick(stack,old,player,player.getInventory().selected,true);
        t.assertTrue(data.x==x-512&&data.z==z-512&&data.colors[96+64*128]!=0,"Exploration adds pixels without recentering");
        player.server.getPlayerList().remove(player);
        t.succeed();
    }
}
