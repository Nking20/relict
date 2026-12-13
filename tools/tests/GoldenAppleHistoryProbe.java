import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModItems;
import com.foam.relict.registry.ModMobEffects;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.SharedConstants;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Real item consumption/effect ticking in memory. No client, server or save is opened. */
class GoldenAppleHistoryProbe {
    static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }

    static class World extends ServerLevel {
        private World() { super(null,null,null,null,null,null,null,false,0L,List.of(),true,null); }
        @Override public FeatureFlagSet enabledFeatures() { return FeatureFlags.VANILLA_SET; }
        @Override public void playSound(Player player,double x,double y,double z,SoundEvent sound,SoundSource source,float volume,float pitch) {}
        @Override public void gameEvent(Holder<GameEvent> event,Vec3 pos,GameEvent.Context context) {}
    }

    static World world() throws Exception {
        var unsafeClass=Class.forName("sun.misc.Unsafe");
        var field=unsafeClass.getDeclaredField("theUnsafe"); field.setAccessible(true);
        var world=(World)unsafeClass.getMethod("allocateInstance",Class.class).invoke(field.get(null),World.class);
        var random=Level.class.getDeclaredField("random"); random.setAccessible(true);
        random.set(world,RandomSource.create(42));
        return world;
    }

    static void register() throws Exception {
        net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        SharedConstants.tryDetectVersion(); Bootstrap.bootStrap();
        var bus=BusBuilder.builder().build(); new RelictMod(bus);
        var nativeFluidTypes=net.neoforged.neoforge.common.NeoForgeMod.class.getDeclaredField("VANILLA_FLUID_TYPES");
        nativeFluidTypes.setAccessible(true);
        ((net.neoforged.neoforge.registries.DeferredRegister<?>)nativeFluidTypes.get(null)).register(bus);
        var nativeAttributes=net.neoforged.neoforge.common.NeoForgeMod.class.getDeclaredField("ATTRIBUTES");
        nativeAttributes.setAccessible(true);
        ((net.neoforged.neoforge.registries.DeferredRegister<?>)nativeAttributes.get(null)).register(bus);
        var frozen=MappedRegistry.class.getDeclaredField("frozen"); frozen.setAccessible(true);
        var holders=MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders"); holders.setAccessible(true);
        var ctor=RegisterEvent.class.getDeclaredConstructor(ResourceKey.class,Registry.class); ctor.setAccessible(true);
        frozen.setBoolean(BuiltInRegistries.REGISTRY,false);
        if(!BuiltInRegistries.REGISTRY.containsKey(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.FLUID_TYPES.location()))
            Registry.register((Registry)BuiltInRegistries.REGISTRY,net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.FLUID_TYPES.location(),net.neoforged.neoforge.registries.NeoForgeRegistries.FLUID_TYPES);
        for (Registry<?> registry:List.of(BuiltInRegistries.ATTRIBUTE,BuiltInRegistries.MOB_EFFECT,BuiltInRegistries.SOUND_EVENT,
                BuiltInRegistries.ARMOR_MATERIAL,net.neoforged.neoforge.registries.NeoForgeRegistries.FLUID_TYPES,
                BuiltInRegistries.FLUID,BuiltInRegistries.BLOCK,BuiltInRegistries.ITEM,
                BuiltInRegistries.ENTITY_TYPE,BuiltInRegistries.BLOCK_ENTITY_TYPE,
                BuiltInRegistries.FEATURE,BuiltInRegistries.TREE_DECORATOR_TYPE,BuiltInRegistries.CREATIVE_MODE_TAB)) {
            frozen.setBoolean(registry,false);
            if (List.of(BuiltInRegistries.FLUID,BuiltInRegistries.BLOCK,BuiltInRegistries.ITEM,
                    BuiltInRegistries.ENTITY_TYPE,BuiltInRegistries.BLOCK_ENTITY_TYPE).contains(registry))
                holders.set(registry,new IdentityHashMap<>());
            bus.post(ctor.newInstance(registry.key(),registry));
        }
    }

    static void ticks(ArmorStand eater,int count) throws Exception {
        var tick=net.minecraft.world.entity.LivingEntity.class.getDeclaredMethod("tickEffects"); tick.setAccessible(true);
        for(int i=0;i<count;i++) tick.invoke(eater);
    }

    public static void main(String[] args) throws Exception {
        register();
        var world=world();
        var ordinary=new ArmorStand(world,0,65,0);
        ordinary.setHealth(1);
        var apple=ModItems.GOLDEN_APPLE.get().getDefaultInstance();
        var food=apple.getFoodProperties(ordinary);
        check(food.nutrition()==4&&food.saturation()==9.6F&&food.canAlwaysEat(),"1.8.9 food values");
        check(!apple.hasFoil(),"1.8.9 ordinary apple has no glint");
        apple.finishUsingItem(world,ordinary);
        check(apple.isEmpty(),"Ordinary apple consumed");
        var effect=ordinary.getEffect(MobEffects.REGENERATION);
        check(effect!=null&&effect.getDuration()==100&&effect.getAmplifier()==1,"Ordinary apple gives Regeneration II/5s");
        var absorption=ordinary.getEffect(MobEffects.ABSORPTION);
        check(absorption!=null&&absorption.getDuration()==2400&&absorption.getAmplifier()==0&&ordinary.getAbsorptionAmount()==4,"Ordinary apple gives Absorption I/2min");
        check(!ordinary.hasEffect(ModMobEffects.CLASSIC_ABSORPTION),"No snapshot refill on ordinary apple");
        check(ordinary.getHealth()==1,"No instant heal");
        ticks(ordinary,50);
        check(ordinary.getHealth()==3,"Actual ticking heals twice in 50 ticks");
        ordinary.setAbsorptionAmount(0);
        ticks(ordinary,600);
        check(ordinary.getAbsorptionAmount()==0,"1.8.9 absorption does not periodically refill");
        ordinary.removeAllEffects();

        var enchanted=new ArmorStand(world,0,65,0);
        enchanted.setHealth(1);
        var god=ModItems.ENCHANTED_GOLDEN_APPLE.get().getDefaultInstance();
        check(god.getFoodProperties(enchanted).nutrition()==4&&god.hasFoil(),"Enchanted food/glint");
        god.finishUsingItem(world,enchanted);
        check(god.isEmpty(),"Enchanted apple consumed");
        check(enchanted.getEffect(MobEffects.REGENERATION).getAmplifier()==4
                &&enchanted.getEffect(MobEffects.REGENERATION).getDuration()==600,"Regeneration V/30s");
        check(enchanted.getEffect(MobEffects.DAMAGE_RESISTANCE).getDuration()==6000
                &&enchanted.getEffect(MobEffects.DAMAGE_RESISTANCE).getAmplifier()==0,"Resistance I/5min");
        check(enchanted.getEffect(MobEffects.FIRE_RESISTANCE).getDuration()==6000,"Fire resistance/5min");
        check(enchanted.getEffect(ModMobEffects.CLASSIC_ABSORPTION).getDuration()==2400
                &&enchanted.getAbsorptionAmount()==4,"Historical absorption I/2min with two hearts");
        enchanted.setAbsorptionAmount(0);
        ticks(enchanted,599);
        check(enchanted.getAbsorptionAmount()==0&&enchanted.hasEffect(ModMobEffects.CLASSIC_ABSORPTION),"Empty shield keeps timer, no early refresh");
        ticks(enchanted,1);
        check(enchanted.getAbsorptionAmount()==4,"13w25a shield refills at 30s");
        ticks(enchanted,600);
        check(enchanted.getAbsorptionAmount()==4,"Full hearts do not accumulate beyond two");
        var regs=new ArrayList<Registry<?>>(); BuiltInRegistries.REGISTRY.forEach(regs::add);
        if(regs.stream().noneMatch(r->r.key().equals(Registries.MOB_EFFECT))) regs.add(BuiltInRegistries.MOB_EFFECT);
        var lookup=new RegistryAccess.ImmutableRegistryAccess(regs);
        var ops=RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE,lookup);
        var saved=MobEffectInstance.CODEC.encodeStart(ops,enchanted.getEffect(ModMobEffects.CLASSIC_ABSORPTION)).getOrThrow();
        var loaded=MobEffectInstance.CODEC.parse(ops,saved).getOrThrow();
        check(loaded.getEffect().is(ModMobEffects.CLASSIC_ABSORPTION)&&loaded.getDuration()==1200,"Effect save/load preserves ID and timer");
        Items.MILK_BUCKET.getDefaultInstance().finishUsingItem(world,enchanted);
        check(enchanted.getActiveEffects().isEmpty()&&enchanted.getMaxAbsorption()==0&&enchanted.getAbsorptionAmount()==0,"Milk removes all effects and historical absorption hearts");
        var natural=new ArmorStand(world,0,65,0);
        ModItems.ENCHANTED_GOLDEN_APPLE.get().getDefaultInstance().finishUsingItem(world,natural);
        ticks(natural,2400);
        check(!natural.hasEffect(ModMobEffects.CLASSIC_ABSORPTION)&&natural.getAbsorptionAmount()==0,"Natural expiry clears snapshot hearts");
        var vanillaFood=Items.GOLDEN_APPLE.getDefaultInstance().getFoodProperties(ordinary);
        check(vanillaFood.nutrition()==4&&vanillaFood.effects().stream().noneMatch(e->e.effect().getEffect().is(ModMobEffects.CLASSIC_REGENERATION)),"Vanilla apple not modified");
        System.out.println("PASS: real consumption, historical effects and pulse rates, snapshot shield refill, milk/expiry, save/load, vanilla isolation.");
    }
}
