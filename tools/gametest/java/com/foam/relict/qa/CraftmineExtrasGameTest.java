package com.foam.relict.qa;

import com.foam.relict.historical.CraftmineGear;
import com.foam.relict.historical.SizePotions;
import com.foam.relict.historical.Springstep;
import com.foam.relict.item.ChargedStaffItem;
import com.foam.relict.world.ForestersCabinStructure;
import com.foam.relict.world.OldWorldKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_survival_test")
@PrefixGameTestTemplate(false)
public final class CraftmineExtrasGameTest {
    @GameTest(template = "survival_update")
    public static void sizePotionsBrewAndReplace(GameTestHelper test) {
        var level = test.getLevel();
        var awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        var small = level.potionBrewing().mix(new ItemStack(Items.RABBIT_HIDE), awkward);
        var big = level.potionBrewing().mix(new ItemStack(Items.EXPERIENCE_BOTTLE), awkward);
        test.assertTrue(small.get(DataComponents.POTION_CONTENTS).is(SizePotions.SMALL_POTION)
                && big.get(DataComponents.POTION_CONTENTS).is(SizePotions.BIG_POTION), "Both brewing recipes exist");
        var cow = EntityType.COW.create(level);
        var pos = test.absolutePos(new BlockPos(3, 6, 3));
        cow.moveTo(pos, 0, 0);
        cow.addEffect(new MobEffectInstance(SizePotions.SMALL, 1800));
        test.assertTrue(Math.abs(cow.getScale() - .5F) < .01F, "The small effect halves a cow's scale");
        level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
        test.assertTrue(!cow.addEffect(new MobEffectInstance(SizePotions.BIG, 1800)) && cow.hasEffect(SizePotions.SMALL),
                "A cramped cow keeps its existing effect");
        level.removeBlock(pos.above(), false);
        test.assertTrue(cow.addEffect(new MobEffectInstance(SizePotions.BIG, 1800))
                        && !cow.hasEffect(SizePotions.SMALL) && Math.abs(cow.getScale() - 1.6F) < .01F,
                "The large effect replaces small with a 1.6x scale");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void wandsLaunchProjectiles(GameTestHelper test) throws ReflectiveOperationException {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(3, 6, 3));
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(pos, 0, 0);
        cast(test, player, CraftmineGear.FIRE_WAND.get(), CraftmineGear.WandFireball.class, 80);
        cast(test, player, CraftmineGear.WIND_WAND.get(), WindCharge.class, 40);
        cast(test, player, CraftmineGear.DISPLACEMENT_WAND.get(), ThrownEnderpearl.class, 120);
        var fireball = level.getEntitiesOfClass(CraftmineGear.WandFireball.class, new AABB(pos).inflate(4)).getFirst();
        var target = pos.east(2);
        level.setBlockAndUpdate(target, Blocks.OAK_PLANKS.defaultBlockState());
        var impact = CraftmineGear.WandFireball.class.getDeclaredMethod("onHit", HitResult.class);
        impact.setAccessible(true);
        impact.invoke(fireball, new BlockHitResult(Vec3.atCenterOf(target), Direction.WEST, target, false));
        test.assertTrue(fireball.isRemoved() && level.getBlockState(target).is(Blocks.OAK_PLANKS)
                        && level.isEmptyBlock(target.above()),
                "The fireball detonates without destroying or igniting the struck block");
        for (var shot : level.getEntitiesOfClass(Projectile.class, new AABB(pos).inflate(4))) {
            if (shot.getOwner() == player) shot.discard();
        }
        test.succeed();
    }

    private static void cast(GameTestHelper test, net.minecraft.world.entity.player.Player player,
                             Item wand, Class<? extends Projectile> expected, int rechargeTicks) {
        var level = test.getLevel();
        var stack = new ItemStack(wand);
        var staff = (ChargedStaffItem) wand;
        long now = level.getGameTime();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        test.assertTrue(staff.charges(stack, now) == 2, "A fresh staff starts with two charges");
        for (int spent = 1; spent <= 2; spent++) {
            test.assertTrue(wand.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                            && stack.getDamageValue() == spent && staff.charges(stack, now) == 2 - spent,
                    "Each successful cast consumes a single charge and durability");
        }
        var zone = new AABB(player.blockPosition()).inflate(4);
        test.assertTrue(level.getEntitiesOfClass(expected, zone).size() == 2,
                "The wand launches two projectiles of type " + expected.getSimpleName());
        test.assertTrue(!wand.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                        && stack.getDamageValue() == 2, "The third cast is blocked until recharge");
        var saved = ItemStack.parse(level.registryAccess(), stack.save(level.registryAccess())).orElseThrow();
        test.assertTrue(staff.charges(saved, now + rechargeTicks - 1) == 0
                        && staff.charges(saved, now + rechargeTicks) == 1
                        && staff.charges(saved, now + 2L * rechargeTicks - 1) == 1
                        && staff.charges(saved, now + 2L * rechargeTicks) == 2,
                "Saved charges refill one at a time at the expected intervals");
        test.assertTrue(staff.charges(wand.getDefaultInstance(), now) == 2, "Each staff stores its own charges");
    }

    @GameTest(template = "survival_update")
    public static void springstepBuildsAndReleasesCharge(GameTestHelper test) throws ReflectiveOperationException {
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var pos = Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(3, 6, 3)));
        player.setPos(pos);
        player.setOnGround(true);
        var boots = CraftmineGear.BOOTS.get().getDefaultInstance();
        player.setItemSlot(EquipmentSlot.FEET, boots);
        var input = Springstep.class.getDeclaredMethod("handle", ServerPlayer.class, byte.class);
        input.setAccessible(true);
        input.invoke(null, player, Springstep.START);
        Springstep.tick(new PlayerTickEvent.Post(player));
        input.invoke(null, player, Springstep.RELEASE);
        test.assertTrue(player.getDeltaMovement().y == 0 && boots.getDamageValue() == 0,
                "Releasing before a leap is charged does not queue a delayed jump");
        input.invoke(null, player, Springstep.START);
        for (int i = 1; i <= 30; i++) {
            player.setPos(pos.add(i * .1, 0, 0));
            Springstep.tick(new PlayerTickEvent.Post(player));
        }
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        var speedId = id("springstep_speed");
        test.assertTrue(speed.getModifier(speedId) != null, "Moving on the ground builds a speed bonus");
        input.invoke(null, player, Springstep.RELEASE);
        test.assertTrue(player.getDeltaMovement().y >= 1 && player.getDeltaMovement().x > .9
                        && boots.getDamageValue() == 1 && speed.getModifier(speedId) == null,
                "Releasing a full charge launches the player and removes the speed bonus");
        var landing = new LivingFallEvent(player, 9, 1);
        Springstep.fall(landing);
        test.assertTrue(landing.getDistance() == 2, "A full leap gives seven blocks of fall protection once");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void cabinPlacesAndSaves(GameTestHelper test) throws ReflectiveOperationException {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var structures = old.registryAccess().registryOrThrow(Registries.STRUCTURE);
        test.assertTrue(structures.get(id("foresters_cabin")) instanceof ForestersCabinStructure,
                "The cabin is a registered old-world structure");
        var chunk = new ChunkPos(test.absolutePos(new BlockPos(64, 170, 112)));
        var origin = new BlockPos(chunk.getMinBlockX(), 170, chunk.getMinBlockZ());
        var pieceType = Class.forName(ForestersCabinStructure.class.getName() + "$CabinPiece");
        var constructor = pieceType.getDeclaredConstructor(BlockPos.class, long.class, int.class);
        constructor.setAccessible(true);
        var piece = (StructurePiece) constructor.newInstance(origin, 7L, 0);
        piece.postProcess(old, old.structureManager(), old.getChunkSource().getGenerator(), RandomSource.create(7),
                piece.getBoundingBox(), chunk, origin);
        test.assertTrue(old.getBlockState(origin.offset(5, 0, 8)).is(Blocks.OAK_TRAPDOOR)
                        && old.getBlockState(origin.offset(5, -2, 8)).is(Blocks.LADDER)
                        && old.isEmptyBlock(origin.offset(6, -2, 8)),
                "The hatch leads down a ladder with an open route into the cellar");
        var chest = (RandomizableContainerBlockEntity) old.getBlockEntity(origin.offset(8, -3, 7));
        test.assertTrue(chest != null && chest.getLootTable().location().equals(id("chests/foresters_cabin")),
                "The cellar chest has the cabin loot table");
        chest.unpackLootTable(null);
        boolean hasSmall = false;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            var contents = chest.getItem(i).get(DataComponents.POTION_CONTENTS);
            hasSmall |= contents != null && contents.is(SizePotions.SMALL_POTION);
        }
        test.assertTrue(hasSmall, "The generated chest contains a small potion");
        var saved = piece.createTag(StructurePieceSerializationContext.fromLevel(old));
        test.assertTrue(saved.getInt("CabinResidents") == 7, "All three residents were placed and recorded");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void cabinHasValidNaturalPlacement(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var registries = old.registryAccess();
        var structure = registries.registryOrThrow(Registries.STRUCTURE).getHolder(id("foresters_cabin")).orElseThrow();
        var set = registries.registryOrThrow(Registries.STRUCTURE_SET).get(id("foresters_cabins"));
        var placement = (RandomSpreadStructurePlacement) set.placement();
        var source = old.getChunkSource();
        var generator = source.getGenerator();
        var start = StructureStart.INVALID_START;
        for (int x = -5; x <= 5 && !start.isValid(); x++) {
            for (int z = -5; z <= 5 && !start.isValid(); z++) {
                var candidate = placement.getPotentialStructureChunk(old.getSeed(), x * placement.spacing(), z * placement.spacing());
                if (!placement.isStructureChunk(source.getGeneratorState(), candidate.x, candidate.z)) continue;
                start = structure.value().generate(registries, generator, generator.getBiomeSource(), source.randomState(),
                        old.getStructureManager(), old.getSeed(), candidate, 0, old, structure.value().biomes()::contains);
            }
        }
        test.assertTrue(start.isValid(), "The seeded old-world terrain has a valid random-spread cabin placement");
        var candidate = start.getChunkPos();
        // GameTest worlds disable natural decoration. Register the start produced by the real placement.
        var chunk = old.getChunk(candidate.x, candidate.z);
        chunk.setStartForStructure(structure.value(), start);
        old.onStructureStartsAvailable(chunk);
        test.assertTrue(generator.findNearestMapStructure(old, HolderSet.direct(structure),
                        candidate.getMiddleBlockPosition(64), 1, false) != null,
                "The old-world generator can locate the cabin");
        test.succeed();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("relict", path);
    }
}
