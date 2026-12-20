package com.foam.relict.potato;

import com.foam.relict.mixin.ExperienceOrbCountAccessor;
import com.foam.relict.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_v101_machines_test")
@PrefixGameTestTemplate(false)
public final class PotatoArchiveMachinesTest {
    private static BlockHitResult hit(BlockPos pos, Direction side) { return new BlockHitResult(Vec3.atCenterOf(pos),side,pos,false); }
    private static void use(GameTestHelper t, BlockPos pos, Player p, ItemStack stack, Direction side) {
        p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        t.getLevel().getBlockState(pos).useItemOn(stack,t.getLevel(),p,InteractionHand.MAIN_HAND,hit(pos,side));
    }

    @GameTest(template="survival_update",timeoutTicks=95)
    public static void cutterFryingAndCooking(GameTestHelper t) {
        var level=t.getLevel();
        var player=t.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var cutter=t.absolutePos(new BlockPos(2,3,2));
        var table=t.absolutePos(new BlockPos(4,3,4));
        level.setBlockAndUpdate(cutter,PotatoArchiveMachines.CUTTER.get().defaultBlockState());
        level.setBlockAndUpdate(table,PotatoArchiveMachines.FRYING_TABLE.get().defaultBlockState().setValue(CampfireBlock.LIT,true));
        var poison=new ItemStack(ModItems.POISONOUS_POTATO.get(),2);
        use(t,cutter,player,poison,Direction.UP);
        use(t,cutter,player,poison,Direction.NORTH);
        t.assertTrue(poison.isEmpty(),"Cutter spends exactly one input each time");
        t.assertTrue(player.getInventory().contains(PotatoArchiveMachines.SLICES.get().getDefaultInstance()),"Top cut produces slices");
        t.assertTrue(player.getInventory().contains(PotatoArchiveMachines.STICKS.get().getDefaultInstance()),"Side cut produces sticks");
        var recipes=level.getRecipeManager();
        var slices=new SingleRecipeInput(PotatoArchiveMachines.SLICES.get().getDefaultInstance());
        var sticks=new SingleRecipeInput(PotatoArchiveMachines.STICKS.get().getDefaultInstance());
        for(var type:java.util.List.of(RecipeType.SMELTING,RecipeType.SMOKING,RecipeType.CAMPFIRE_COOKING)) {
            var c=recipes.getRecipeFor(type,slices,level).orElseThrow().value().getResultItem(level.registryAccess());
            var f=recipes.getRecipeFor(type,sticks,level).orElseThrow().value().getResultItem(level.registryAccess());
            t.assertTrue(c.is(PotatoArchiveMachines.CHIPS.get()) && f.is(PotatoArchiveMachines.FRIES.get()),"Cooking pipeline for "+type);
        }
        var rejected=PotatoMaterials.CORRUPTED_PEELS.get().getDefaultInstance();
        use(t,table,player,rejected,Direction.UP);
        t.assertTrue(!rejected.isEmpty(),"Corrupted peels cannot be fried");
        var peel=PotatoMaterials.PEELS.get().getDefaultInstance();
        var raw=ModItems.POTATO.get().getDefaultInstance();
        use(t,table,player,peel,Direction.UP);
        use(t,table,player,raw,Direction.UP);
        t.assertTrue(peel.isEmpty() && raw.isEmpty(),"Frying table accepts regular peels and the old potato item");
        var camp=(CampfireBlockEntity)level.getBlockEntity(table);
        t.assertTrue(camp!=null && camp.getType().isValid(camp.getBlockState()),"Native campfire tile remains valid on the frying table across loads");
        var saved = camp.saveWithoutMetadata(level.registryAccess());
        var lengths=saved.getIntArray("CookingTotalTimes");
        t.assertTrue(lengths.length==4 && lengths[0]>0 && lengths[1]>0,"Both historical foods entered actual saved slots");
        saved.putIntArray("CookingTimes",new int[]{lengths[0]-5,lengths[1]-5,0,0});
        camp.loadWithComponents(saved,level.registryAccess());
        t.assertTrue(camp.getItems().get(0).is(PotatoMaterials.PEELS.get()) && camp.getItems().get(1).is(ModItems.POTATO.get()),"Both items survive the native CampfireBlockEntity save/load");
        var tableState=level.getBlockState(table);
        var ticker=PotatoArchiveMachines.FRYING_TABLE.get().getTicker(level,tableState,net.minecraft.world.level.block.entity.BlockEntityType.CAMPFIRE);
        t.assertTrue(ticker!=null && tableState.getValue(CampfireBlock.LIT),"The custom block uses the native lit campfire ticker");
        // Explicitly tick the same native ticker in this fixture; forced GameTest chunks can differ in ticket timing.
        // Inspect the drops immediately so normal physics cannot carry them out of the queried area.
        for(int tick=0;tick<6;tick++) ticker.tick(level,table,tableState,camp);
        var drops = level.getEntitiesOfClass(ItemEntity.class,new AABB(table).inflate(2));
        t.assertTrue(drops.stream().anyMatch(i->i.getItem().is(PotatoArchiveMachines.HASH_BROWNS.get())),"Real frying output ejects hash browns: "+drops.stream().map(ItemEntity::getItem).toList());
        t.assertTrue(drops.stream().anyMatch(i->i.getItem().is(ModItems.BAKED_POTATO.get())),"Real frying output ejects the baked old potato: "+drops.stream().map(ItemEntity::getItem).toList());
        player.server.getPlayerList().remove(player);
        t.succeed();
    }

    @GameTest(template="survival_update",timeoutTicks=110)
    public static void batterySwitchesRedstoneAndShocksOnContact(GameTestHelper t) {
        var level=t.getLevel();
        var pos=t.absolutePos(new BlockPos(3,3,3));
        var lamp=pos.east();
        var player=t.makeMockServerPlayerInLevel();
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos,PotatoArchiveMachines.BATTERY.get().defaultBlockState());
        level.setBlockAndUpdate(lamp,Blocks.REDSTONE_LAMP.defaultBlockState());
        var cow=EntityType.COW.create(level);
        cow.setNoAi(true);cow.setPos(pos.getX()+.5,pos.getY()+.375,pos.getZ()+.5);
        level.addFreshEntity(cow);
        t.assertTrue(level.getSignal(pos,Direction.EAST)==0 && !level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT),"New battery is safe and unpowered");
        t.runAfterDelay(12,()->{
            t.assertTrue(cow.getHealth()==cow.getMaxHealth(),"Off battery is harmless");
            level.getBlockState(pos).useWithoutItem(level,player,hit(pos,Direction.UP));
            t.assertTrue(level.getSignal(pos,Direction.EAST)==15 && level.getSignal(pos,Direction.UP)==15,"On battery emits historical level 15");
            t.assertTrue(level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT),"An actual neighboring redstone device turns on");
        });
        t.runAfterDelay(32,()->{
            t.assertTrue(cow.getHealth()<cow.getMaxHealth() && cow.getHealth()>cow.getMaxHealth()-5,"Live contact causes modest rather than large damage");
            level.getBlockState(pos).useWithoutItem(level,player,hit(pos,Direction.UP));
        });
        t.runAfterDelay(41,()->{
            t.assertTrue(level.getSignal(pos,Direction.EAST)==0 && !level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT),"Neighbor depowers after the second click");
            player.server.getPlayerList().remove(player);
            t.succeed();
        });
    }

    @GameTest(template="survival_update",timeoutTicks=130)
    public static void brainAccountsForMergedOrbsAndReturnsExactXp(GameTestHelper t) {
        var level=t.getLevel();
        var pos=t.absolutePos(new BlockPos(5,3,5));
        var state=PotatoArchiveMachines.BIG_BRAIN.get().defaultBlockState();
        level.setBlockAndUpdate(pos,state);
        var store=(PotatoArchiveMachines.BrainStore)level.getBlockEntity(pos);
        var orb=new ExperienceOrb(level,pos.getX()+.50,pos.getY()+.86,pos.getZ()+.50,430);
        orb.setNoGravity(true);orb.setDeltaMovement(Vec3.ZERO);
        ((ExperienceOrbCountAccessor)orb).relict$setCount(3);
        level.addFreshEntity(orb);
        t.runAfterDelay(19,()->{
            t.assertTrue(!orb.isAlive() && store.storedExperience()==290,"1290 merged XP produces one full pod and 290 retained XP");
            var output=level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(2));
            t.assertTrue(output.stream().filter(e->e.getItem().is(PotatoArchiveMachines.KNOWLEDGE.get())
                    && e.getItem().getOrDefault(PotatoArchiveMachines.STORED_XP.get(),0)==1000).count()==1,"Exactly one full pod was emitted");
            var saved=store.saveWithoutMetadata(level.registryAccess());
            var reopened=PotatoArchiveMachines.BIG_BRAIN.get().newBlockEntity(pos,state);
            reopened.loadWithComponents(saved,level.registryAccess());
            t.assertTrue(reopened.storedExperience()==290,"Unloaded brain’s remainder survives NBT");
            level.destroyBlock(pos,true);
        });
        t.runAfterDelay(25,()->{
            var output=level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(2));
            t.assertTrue(output.stream().filter(e->e.getItem().is(PotatoArchiveMachines.KNOWLEDGE.get())
                    && e.getItem().getOrDefault(PotatoArchiveMachines.STORED_XP.get(),0)==290).count()==1,"Breaking drops the stored remainder once");
            var a=PotatoArchiveMachines.knowledge(290);var b=PotatoArchiveMachines.knowledge(1000);
            t.assertTrue(!ItemStack.isSameItemSameComponents(a,b),"Unequal stored XP never merges");
            a.setCount(2);
            var player=t.makeMockServerPlayerInLevel();player.setGameMode(GameType.SURVIVAL);
            player.getFoodData().setFoodLevel(7);
            PotatoArchiveMachines.KNOWLEDGE.get().finishUsingItem(a,level,player);
            t.assertTrue(a.getCount()==1 && player.totalExperience==290 && player.getFoodData().getFoodLevel()==7,"Eating one stacked pod gives exactly its XP and no food");
            player.server.getPlayerList().remove(player);
            t.succeed();
        });
    }
}
