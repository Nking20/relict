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
        t.assertTrue(OldWorldMap.origin(-1)==-4096&&OldWorldMap.origin(4096)==4096,"Tile origins are consistent across zero");
        var survey=new OldWorldMap.Data(-4096,0);
        var at=new BlockPos(-4064,60,64);
        survey.mark(at,"album");survey.mark(at,"album");
        survey.mark(new BlockPos(0,60,64),"album");
        survey.colors[257]=4;
        var other=new OldWorldMap.Data(-4096,0);
        t.assertTrue(other.marks.isEmpty()&&other.colors[257]==0,"Independent sheets do not share discoveries");
        t.assertTrue(!survey.editAlbum(3,4,false,"Never create pins from packets"),"Missing marks are not editable");
        t.assertTrue(survey.editAlbum(32,64,false,"  Eastern Gate  "),"Album mark can be named");
        survey.mark(at,"album");
        survey.mark(at,"sphinx");
        t.assertTrue(OldWorldMap.cleanName("x".repeat(40)).length()==OldWorldMap.MAX_NAME,"Names are bounded");
        var copy=OldWorldMap.Data.load(survey.save(new CompoundTag(),t.getLevel().registryAccess()),t.getLevel().registryAccess());
        t.assertTrue(copy.marks.equals(survey.marks)&&copy.marks.size()==2&&copy.colors[257]==4,"Marks and terrain survive reload, without duplicate or out-of-range marks");
        t.assertTrue(copy.marks.getFirst().name().equals("Eastern Gate"),"Album name survives reload");
        copy.mark(at.east(),"album");
        t.assertTrue(copy.editAlbum(32,64,true,"")&&copy.marks.size()==2&&copy.marks.getLast().exactX()==33,"Deleting album pins leaves another gate in the same cell intact");
        t.succeed();
    }
    @GameTest(template="survival_update")
    public static void vanillaDisplayMigratesLegacyFrameAndOffhand(GameTestHelper t){
        var player=t.makeMockServerPlayerInLevel();
        var id=java.util.UUID.randomUUID();
        var legacy=new net.minecraft.world.item.ItemStack(com.foam.relict.registry.ModItems.OLD_WORLD_MAP.get());
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,legacy,n->n.putUUID("Survey",id));
        var data=new OldWorldMap.Data(-4096,0);
        data.mark(new BlockPos(-4000,70,64),"moai");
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
}
