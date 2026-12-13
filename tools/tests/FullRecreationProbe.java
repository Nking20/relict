import com.foam.relict.historical.*;
import com.foam.relict.world.*;
import com.mojang.blaze3d.vertex.*;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.vehicle.MinecartChest;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.levelgen.structure.structures.*;
import net.minecraft.world.level.storage.loot.*;

/** Real native registrations and isolated structure/model checks; no world/save is opened. */
class FullRecreationProbe {
    static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    static ResourceLocation id(String s){return ResourceLocation.fromNamespaceAndPath("relict",s);}
    static class RockWorld extends ExpansionEProbe.BlockWorld {
        @Override net.minecraft.world.level.block.state.BlockState get(BlockPos p){return blocks.getOrDefault(p,com.foam.relict.registry.ModBlocks.STONE.get().defaultBlockState());}
    }
    static class SpawnerWorld extends RockWorld {
        final Map<BlockPos,net.minecraft.world.level.block.entity.SpawnerBlockEntity> spawners=new HashMap<>();
        final Map<BlockPos,com.foam.relict.restoration.RestorationContent.AlphaChestEntity> chests=new HashMap<>();
        final Map<ChunkPos,net.minecraft.world.level.chunk.ProtoChunk> chunks=new HashMap<>();
        Registry<net.minecraft.world.level.biome.Biome> biomeRegistry;
        @Override public Object invoke(Object proxy,Method method,Object[] args)throws Throwable{
            if(method.getName().equals("getBlockEntity")){var pos=(BlockPos)args[0];return spawners.containsKey(pos)?spawners.get(pos):chests.get(pos);}
            if(method.getName().equals("getBiome")||method.getName().equals("getNoiseBiome"))return ExpansionEProbe.lookupForTests.lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(Registries.BIOME,id("old_forest")));
            if(method.getName().equals("getChunk")){
                if(biomeRegistry==null){biomeRegistry=new MappedRegistry<>(Registries.BIOME,com.mojang.serialization.Lifecycle.stable());Registry.register(biomeRegistry,net.minecraft.world.level.biome.Biomes.PLAINS,ExpansionEProbe.lookupForTests.lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(Registries.BIOME,id("old_forest"))).value());}
                ChunkPos pos=args[0] instanceof BlockPos p?new ChunkPos(p):new ChunkPos((int)args[0],(int)args[1]);
                return chunks.computeIfAbsent(pos,p->new net.minecraft.world.level.chunk.ProtoChunk(p,net.minecraft.world.level.chunk.UpgradeData.EMPTY,LevelHeightAccessor.create(0,128),biomeRegistry,null));
            }
            Object result=super.invoke(proxy,method,args);
            if((method.getName().equals("setBlock")||method.getName().equals("setBlockAndUpdate"))&&args[1] instanceof net.minecraft.world.level.block.state.BlockState s&&s.is(Blocks.SPAWNER)){
                var pos=((BlockPos)args[0]).immutable();spawners.put(pos,new net.minecraft.world.level.block.entity.SpawnerBlockEntity(pos,s));
            }
            if((method.getName().equals("setBlock")||method.getName().equals("setBlockAndUpdate"))&&args[1] instanceof net.minecraft.world.level.block.state.BlockState s&&s.is(com.foam.relict.restoration.RestorationContent.CHEST.get())){
                var pos=((BlockPos)args[0]).immutable();chests.put(pos,new com.foam.relict.restoration.RestorationContent.AlphaChestEntity(pos,s));
            }
            return result;
        }
    }
    public static void main(String[] args)throws Exception{
        CleanupUProbe.main(args);
        var attr=net.neoforged.neoforge.common.CommonHooks.class.getDeclaredField("FORGE_ATTRIBUTES");attr.setAccessible(true);
        var attrs=(Map)attr.get(null);
        attrs.put(HistoricalContent.ICEOLOGER.get(),Iceologer.attributes().build());
        attrs.put(HistoricalContent.RED_DRAGON.get(),RedDragon.attributes().build());
        attrs.put(HistoricalContent.CAVE_SPIDER.get(),net.minecraft.world.entity.monster.CaveSpider.createCaveSpider().build());
        var world=AdditionTProbe.world();
        var dragon=HistoricalContent.RED_DRAGON.get().create(world);var ice=HistoricalContent.ICEOLOGER.get().create(world);var cave=HistoricalContent.CAVE_SPIDER.get().create(world);
        check(dragon!=null&&ice!=null&&cave!=null,"Independent entities instantiate");
        check(!dragon.noPhysics&&dragon.getMaxHealth()==40&&dragon.getType()!=EntityType.ENDER_DRAGON,"Dragon retains collision and independent health/type");
        check(ice.getType()!=EntityType.VINDICATOR&&cave.getType()!=EntityType.CAVE_SPIDER&&cave.getMaxHealth()==12,"Independent illager and cave spider");
        var chest=new MinecartChest(world,0,70,0);var original=ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.withDefaultNamespace("chests/abandoned_mineshaft"));
        chest.setLootTable(original,123456);OldMineshaftStructure.historicalLoot(chest);
        check(chest.getLootTable().location().equals(id("chests/old_mineshaft"))&&chest.getLootTableSeed()==123456,"Mineshaft loot redirected without altering seed");
        var other=ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.withDefaultNamespace("chests/simple_dungeon"));chest.setLootTable(other,9);OldMineshaftStructure.historicalLoot(chest);
        check(chest.getLootTable().equals(other)&&chest.getLootTableSeed()==9,"Other loot tables untouched");
        var strongholdChest=new com.foam.relict.restoration.RestorationContent.AlphaChestEntity(BlockPos.ZERO,com.foam.relict.restoration.RestorationContent.CHEST.get().defaultBlockState());
        strongholdChest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.withDefaultNamespace("chests/stronghold_library")),7654);
        OldStrongholdPiece.historicalLoot(strongholdChest);
        check(strongholdChest.getLootTable().location().equals(id("chests/old_stronghold_library"))&&strongholdChest.getLootTableSeed()==7654,"Stronghold loot and seed redirected");
        strongholdChest.setLootTable(other,33);OldStrongholdPiece.historicalLoot(strongholdChest);
        check(strongholdChest.getLootTable().equals(other)&&strongholdChest.getLootTableSeed()==33,"Unrelated chest table unchanged");
        var spiderWorld=new SpawnerWorld();var fixedRandom=new net.minecraft.world.level.levelgen.LegacyRandomSource(3){@Override public int nextInt(int bound){if(bound==3)return 1;if(bound==23)return 0;return bound-1;}};
        var corridor=new MineshaftPieces.MineShaftCorridor(0,fixedRandom,new BoundingBox(0,20,0,2,22,14),Direction.SOUTH,MineshaftStructure.Type.NORMAL);
        new OldMineshaftStructure.WoodPiece(corridor).postProcess(spiderWorld.level,null,null,fixedRandom,new BoundingBox(-16,0,-16,31,127,31),new ChunkPos(0,0),BlockPos.ZERO);
        check(spiderWorld.spawners.size()==1,"Actual mine corridor produced one spider spawner");
        var spawner=spiderWorld.spawners.values().iterator().next();
        check(spawner.getSpawner().save(new net.minecraft.nbt.CompoundTag()).toString().contains("relict:classic_cave_spider"),"Spawner saves independent classic cave spider ID");
        for(var b:List.of(Blocks.STONE_BRICKS,Blocks.MOSSY_STONE_BRICKS,Blocks.CRACKED_STONE_BRICKS,Blocks.INFESTED_STONE_BRICKS,Blocks.STONE_BRICK_STAIRS,Blocks.STONE_BRICK_SLAB,Blocks.COBBLESTONE,Blocks.COBBLESTONE_STAIRS,Blocks.OAK_DOOR,Blocks.CHEST))
            for(var state:b.getStateDefinition().getPossibleStates())check(OldStrongholdPiece.original(OldStrongholdPiece.historical(state)).equals(state),"All block properties round-trip: "+state);
        var context=new StructurePieceSerializationContext(null,RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY),null);
        for(Direction direction:Direction.Plane.HORIZONTAL){
            var nativePiece=new StrongholdPieces.Straight(0,RandomSource.create(19),new BoundingBox(0,20,0,6,24,6),direction);
            var wrapped=new OldStrongholdPiece(nativePiece);var data=wrapped.createTag(context);
            var loaded=BuiltInRegistries.STRUCTURE_PIECE.get(id("old_stronghold_piece")).load(context,data);
            check(loaded instanceof OldStrongholdPiece&&loaded.createTag(context).equals(data),"Stronghold delegate round-trips at "+direction);
            var blocks=new RockWorld();
            wrapped.postProcess(blocks.level,null,null,RandomSource.create(31),new BoundingBox(-16,0,-16,31,127,31),new ChunkPos(0,0),BlockPos.ZERO);
            check(blocks.blocks.values().stream().anyMatch(s->s.is(OldStrongholdMaterials.BRICKS.get())||s.is(OldStrongholdMaterials.MOSSY.get())||s.is(OldStrongholdMaterials.CRACKED.get())),"Real stronghold writes old brick at "+direction);
            check(blocks.blocks.values().stream().noneMatch(s->s.is(Blocks.STONE_BRICKS)||s.is(Blocks.MOSSY_STONE_BRICKS)||s.is(Blocks.CRACKED_STONE_BRICKS)),"No vanilla brick writes at "+direction);
        }
        var portalWorld=new SpawnerWorld();
        var portal=new StrongholdPieces.PortalRoom(0,new BoundingBox(0,20,0,10,27,15),Direction.SOUTH);
        new OldStrongholdPiece(portal).postProcess(portalWorld.level,null,null,RandomSource.create(41),new BoundingBox(-16,0,-16,31,127,31),new ChunkPos(0,0),BlockPos.ZERO);
        check(portalWorld.blocks.values().stream().filter(s->s.is(Blocks.END_PORTAL_FRAME)).count()==12,"Real stronghold portal room retains all twelve end frames");
        check(portalWorld.spawners.values().stream().anyMatch(s->s.getSpawner().save(new net.minecraft.nbt.CompoundTag()).toString().contains("minecraft:silverfish")),"Portal room retains silverfish spawner");
        var libraryWorld=new SpawnerWorld();
        var library=new StrongholdPieces.Library(0,RandomSource.create(3),new BoundingBox(0,20,0,13,25,14),Direction.SOUTH);
        new OldStrongholdPiece(library).postProcess(libraryWorld.level,null,null,RandomSource.create(31),new BoundingBox(-16,0,-16,31,127,31),new ChunkPos(0,0),BlockPos.ZERO);
        check(libraryWorld.blocks.values().stream().anyMatch(s->s.is(Blocks.BOOKSHELF)),"Native library retains shelves");
        check(libraryWorld.chests.values().stream().anyMatch(c->c.getLootTable()!=null&&c.getLootTable().location().equals(id("chests/old_stronghold_library"))),"Library really places an old chest with old loot");
        var client=(ExpansionEProbe.CallbackLevel)ExpansionEProbe.allocate(ExpansionEProbe.CallbackLevel.class);
        var clientFlag=Level.class.getDeclaredField("isClientSide");clientFlag.setAccessible(true);clientFlag.setBoolean(client,true);
        var visual=new EnderDragon(EntityType.ENDER_DRAGON,client);visual.oFlapTime=.1F;visual.flapTime=.2F;
        var model=new EnderDragonRenderer.DragonModel(EnderDragonRenderer.createBodyLayer().bakeRoot());model.prepareMobModel(visual,0,0,.5F);
        int[] vertices={0};VertexConsumer sink=(VertexConsumer)Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(),new Class[]{VertexConsumer.class},(p,m,a)->{
            if(m.getName().equals("addVertex"))vertices[0]++;
            if(m.isDefault())return InvocationHandler.invokeDefault(p,m,a==null?new Object[0]:a);
            if(m.getReturnType().isAssignableFrom(VertexConsumer.class))return p;
            return null;
        });
        for(int yaw:new int[]{0,90,180,270}){var pose=new PoseStack();pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));model.renderToBuffer(pose,sink,0,0,0xffff5555);}
        check(vertices[0]>100,"Native dragon model renders all four directions without world access");
        System.out.println("FULL PASS: independent living entities, old minecart loot and seed, all stronghold block states and four-direction native pieces/save-load, four dragon model renders. Does not claim GPU or in-game QA.");
    }
}
