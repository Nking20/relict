package com.foam.relict.qa;

import com.foam.relict.prim.PrimContent;
import com.foam.relict.world.OldWorldKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.gametest.*;
import static com.foam.relict.world.FarmsteadStructure.id;

@GameTestHolder("relict_historic_wonders_test")
@PrefixGameTestTemplate(false)
public final class HistoricWondersGameTest {
    @GameTest(template="survival_update",timeoutTicks=400)
    public static void candidatesPlaceAndLocate(GameTestHelper test) throws Exception {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var cmd = old.getServer().createCommandSourceStack().withLevel(old).withSuppressedOutput();
        var dispatcher = old.getServer().getCommands().getDispatcher();
        var explorationLandmarks = java.util.Set.of("newgrange", "petra", "great_zimbabwe", "nan_madol");
        for(var name:new String[]{"gobekli_tepe","tiwanaku_sun_gate","stonehenge","obelisk",
                "newgrange","petra","great_zimbabwe","nan_madol","sphinx"}){
            // The game test server disables automatic structure starts. Generate one native
            // candidate on the configured grid, then exercise the actual locate dispatcher.
            var registries=old.registryAccess();
            var structure=registries.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(id(name));
            var set=registries.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET).get(id(name));
            var grid=(net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement)set.placement();
            var source=old.getChunkSource();
            var gen=source.getGenerator();
            int samples=0;
            outer:for(int r=0;r<=40;r++)for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
                if(Math.max(Math.abs(x),Math.abs(z))!=r)continue;
                var cp=grid.getPotentialStructureChunk(old.getSeed(),x*grid.spacing(),z*grid.spacing());
                var start=structure.generate(registries,gen,gen.getBiomeSource(),source.randomState(),
                        old.getStructureManager(),old.getSeed(),cp,0,old,structure.biomes()::contains);
                if(!start.isValid())continue;
                samples++;
                if(samples == 3)break outer;
                if(samples > 1)continue;
                var target=old.getChunk(cp.x,cp.z);
                target.setStartForStructure(structure,start);
                old.onStructureStartsAvailable(target);
                var box=start.getBoundingBox();
                for(int u=box.minX()>>4;u<=box.maxX()>>4;u++)for(int v=box.minZ()>>4;v<=box.maxZ()>>4;v++){
                    var part=old.getChunk(u,v).getPos();
                    var clip=new net.minecraft.world.level.levelgen.structure.BoundingBox(part.getMinBlockX(),old.getMinBuildHeight(),part.getMinBlockZ(),
                            part.getMaxBlockX(),old.getMaxBuildHeight()-1,part.getMaxBlockZ());
                    start.placeInChunk(old,old.structureManager(),gen,RandomSource.create(65),clip,part);
                }
                var from=net.minecraft.world.phys.Vec3.atCenterOf(cp.getBlockAt(1,80,1));
                test.assertTrue(dispatcher.execute("locate structure relict:"+name,cmd.withLevel(old).withPosition(from))<=24,"Locate "+name);
                System.out.println("Historic wonder candidate placed and located: " + name + " at " + cp);
                var souvenir = switch (name) {
                    case "stonehenge" -> PrimContent.MINI_STONEHENGE.get();
                    case "obelisk" -> PrimContent.MINI_OBELISK.get();
                    default -> null;
                };
                if (souvenir != null) {
                    test.assertTrue(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE).isCorrectToolForDrops(souvenir.defaultBlockState()),"The miniature is recoverable with a pickaxe");
                    long count = java.util.stream.StreamSupport.stream(BlockPos.betweenClosed(
                            box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()).spliterator(), false)
                            .filter(pos -> old.getBlockState(pos).is(souvenir)).count();
                    test.assertTrue(count == 1, "One corresponding miniature per " + name + ", got " + count);
                }
                if(name.equals("sphinx")||name.equals("obelisk")){
                    var loot=id(name.equals("sphinx")?"chests/historic_landmark":"chests/statue_cache");
                    var caches=java.util.stream.StreamSupport.stream(BlockPos.betweenClosed(
                            box.minX(),box.minY(),box.minZ(),box.maxX(),box.maxY(),box.maxZ()).spliterator(),false)
                            .filter(pos->old.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity chest
                                    &&chest.getLootTable()!=null&&chest.getLootTable().location().equals(loot))
                            .map(BlockPos::immutable).toList();
                    test.assertTrue(caches.size()==1&&old.isEmptyBlock(caches.getFirst().above()),"Concealed chest in "+name+" has loot and opening space");
                }
                if (explorationLandmarks.contains(name)) {
                    var guards=old.getEntitiesOfClass(com.foam.relict.history.LowHeadSteve.class,
                            new net.minecraft.world.phys.AABB(box.minX(),box.minY(),box.minZ(),box.maxX()+1,box.maxY()+1,box.maxZ()+1))
                            .stream().filter(guard->box.isInside(guard.homePosition())).toList();
                    test.assertTrue(guards.size()==1,"One permanent Black Steve per "+name+", found "+guards.size());
                    var guard=guards.getFirst();
                    test.assertTrue(guard.getMaxHealth()==30&&guard.getHealth()==30&&guard.isPersistenceRequired()
                            &&!guard.getMainHandItem().isEmpty()&&java.util.stream.StreamSupport.stream(guard.getArmorSlots().spliterator(),false).allMatch(stack->!stack.isEmpty()),
                            "The guardian has full combat equipment and 30 health");
                    // The rectangular bounding box also encloses the unoccupied area around an irregular ruin.
                    // A neighboring trail cache is not one of the landmark's own treasure containers.
                    var chests = java.util.stream.StreamSupport.stream(BlockPos.betweenClosed(
                            box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()).spliterator(), false)
                            .filter(pos -> old.getBlockState(pos).is(com.foam.relict.restoration.RestorationContent.CHEST.get()))
                            .filter(pos -> old.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity container
                                    && container.getLootTable() != null && container.getLootTable().location().equals(id("chests/historic_landmark")))
                            .map(BlockPos::immutable).toList();
                    test.assertTrue(chests.size() == 1, "One landmark loot container per " + name + ", found " + chests.size());
                    if (name.equals("nan_madol")) {
                        test.assertTrue(chests.getFirst().getY() > gen.getSeaLevel(), "The island treasury is above sea level");
                    }
                }
            }
            test.assertTrue(samples == 3,"Expected three legal candidates for "+name+", got "+samples);
        }
        test.succeed();
    }

    @GameTest(template="survival_update")
    public static void newMiniatureModelsAndLoot(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 2, 1));
        var models = java.util.List.of(PrimContent.MINI_PAGODA.get(), PrimContent.MINI_TRIUMPHAL_ARCH.get(),
                PrimContent.MINI_BRICK_MAUSOLEUM.get());
        for (var model : models) {
            for (var facing : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                var state = model.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, facing);
                level.setBlock(pos, state, 2);
                var shape = state.getShape(level, pos);
                test.assertTrue(!shape.isEmpty() && shape.bounds().minY == 0 && shape.bounds().maxY <= 1,
                        "Miniature sits on the floor and fits in one block");
                test.assertTrue(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE)
                        .isCorrectToolForDrops(state), "Miniature is recoverable with a pickaxe");
                var drops = net.minecraft.world.level.block.Block.getDrops(state, level, pos, null);
                test.assertTrue(drops.size() == 1 && drops.getFirst().is(model.asItem()), "Miniature drops itself");
            }
        }
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, id("chests/historic_landmark"));
        var table = level.getServer().reloadableRegistries().getLootTable(key);
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, pos.getCenter())
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        var seen = new java.util.HashSet<net.minecraft.world.item.Item>();
        for (long seed = 1; seed <= 256; seed++) {
            int count = 0;
            var loot=table.getRandomItems(params,seed);
            test.assertTrue(loot.stream().mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()>=9,
                    "Landmark treasure contains substantial materials and supplies");
            for (var stack : loot) {
                if (models.stream().anyMatch(model -> stack.is(model.asItem()))) {
                    seen.add(stack.getItem());
                    count += stack.getCount();
                }
            }
            test.assertTrue(count <= 1, "At most one miniature from a landmark chest");
        }
        test.assertTrue(seen.size() == models.size(), "All three miniature buildings are lootable");
        test.succeed();
    }
}
