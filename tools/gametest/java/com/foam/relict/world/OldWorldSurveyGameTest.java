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
}
