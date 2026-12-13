package com.foam.relict.history;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModCreativeTabs;
import com.foam.relict.world.OldWorldKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Giant;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class History020Mobs {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(
            net.minecraft.core.registries.Registries.ENTITY_TYPE, RelictMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<LowHeadSteve>> LOW_HEAD_STEVE = ENTITIES.register("low_head_steve",
            () -> EntityType.Builder.of(LowHeadSteve::new, MobCategory.MISC).sized(0.6F, 1.8F)
                    .eyeHeight(1.62F).clientTrackingRange(8).build("relict:low_head_steve"));
    public static final DeferredHolder<EntityType<?>, EntityType<OldGiant>> GIANT = ENTITIES.register("giant",
            () -> EntityType.Builder.of(OldGiant::new, MobCategory.MONSTER).sized(3.6F, 12.0F)
                    .eyeHeight(10.44F).clientTrackingRange(12).build("relict:giant"));
    static {
        egg("low_head_steve", LOW_HEAD_STEVE, 0x252225, 0x377372);
        egg("giant", GIANT, 0x305c21, 0x4c629f);
        ENTITIES.addAlias(id("monster"), id("old_zombie"));
        ITEMS.addAlias(id("monster_spawn_egg"), id("old_zombie_spawn_egg"));
        for (String retired : new String[]{"black_steve", "rana"}) {
            ENTITIES.addAlias(id(retired), id("human_npc"));
            ITEMS.addAlias(id(retired + "_spawn_egg"), id("human_npc_spawn_egg"));
        }
    }

    private History020Mobs() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, path);
    }

    private static void egg(String name, DeferredHolder<EntityType<?>, ? extends EntityType<? extends Mob>> type,
                            int shell, int spots) {
        ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, shell, spots, new Item.Properties()));
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener(History020Mobs::attributes);
        bus.addListener(History020Mobs::placements);
        bus.addListener(History020Mobs::creative);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(LOW_HEAD_STEVE.get(), LowHeadSteve.attributes().build());
        event.put(GIANT.get(), OldGiant.attributes().build());
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        var op = RegisterSpawnPlacementsEvent.Operation.REPLACE;
        var height = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        event.register(GIANT.get(), SpawnPlacementTypes.ON_GROUND, height, History020Mobs::giantSpawn, op);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ModCreativeTabs.MAIN.getKey()) || event.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)) {
            ITEMS.getEntries().forEach(item -> event.accept(item.get()));
        }
    }

    private static boolean oldWorld(ServerLevelAccessor level) {
        return level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD);
    }

    private static boolean giantSpawn(EntityType<OldGiant> type, ServerLevelAccessor level, MobSpawnType reason,
                                      BlockPos pos, RandomSource random) {
        if (!oldWorld(level) || pos.getY() < level.getSeaLevel() || pos.getY() + 12 > level.getMaxBuildHeight()
                || !outsideGiantSpawnBuffer(pos, level.getLevel().getSharedSpawnPos())
                || random.nextInt(24) != 0 || !level.canSeeSky(pos)
                || !Monster.checkMonsterSpawnRules(type, level, reason, pos, random)) {
            return false;
        }
        // Do not load neighboring chunks to test the 3.6 x 12 bounding box.
        return level.getLevel().hasChunksAt(pos.offset(-2, 0, -2), pos.offset(2, 0, 2))
                && level.noCollision(type.getDimensions().makeBoundingBox(pos.getX() + .5D, pos.getY(), pos.getZ() + .5D));
    }

    public static boolean outsideGiantSpawnBuffer(BlockPos pos, BlockPos spawn) {
        return flatDistanceSquared(pos, BlockPos.ZERO) >= 96L * 96L && flatDistanceSquared(pos, spawn) >= 96L * 96L;
    }

    private static long flatDistanceSquared(BlockPos a, BlockPos b) {
        long x = (long)a.getX() - b.getX(), z = (long)a.getZ() - b.getZ();
        return x * x + z * z;
    }

    public static final class OldGiant extends Giant {
        public OldGiant(EntityType<? extends Giant> type, Level level) {
            super(type, level);
            getNavigation().setMaxVisitedNodesMultiplier(0.6F);
            xpReward = 12;
        }

        public static AttributeSupplier.Builder attributes() {
            return Giant.createAttributes().add(Attributes.ATTACK_DAMAGE, 20)
                    .add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 24)
                    .add(Attributes.STEP_HEIGHT, 1.25);
        }

        @Override protected void registerGoals() { simpleHostileGoals(this, 100); }
        @Override public float getWalkTargetValue(BlockPos pos, LevelReader level) { return 0; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ZOMBIE_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ZOMBIE_DEATH; }
    }

    private static void simpleHostileGoals(Monster mob, int strollInterval) {
        mob.goalSelector.addGoal(0, new FloatGoal(mob));
        mob.goalSelector.addGoal(2, new MeleeAttackGoal(mob, 1.0, false));
        var stroll = new WaterAvoidingRandomStrollGoal(mob, 0.8F, 0.0F);
        stroll.setInterval(strollInterval);
        mob.goalSelector.addGoal(5, stroll);
        mob.goalSelector.addGoal(6, new RandomLookAroundGoal(mob));
        mob.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(mob, Player.class, 15, true, false, null));
    }
}
