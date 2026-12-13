package com.foam.relict.historical;

import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModItems;
import com.foam.relict.restoration.RestorationContent;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.*;

/** PE netherrack-spire reactor. Progress is saved on the core, not a transient scheduler. */
public final class NetherReactorBlock extends BaseEntityBlock {
    public static final MapCodec<NetherReactorBlock> CODEC=simpleCodec(NetherReactorBlock::new);
    public static final IntegerProperty PHASE=IntegerProperty.create("phase",0,2);
    public static final int DURATION=180*20;
    public static final int MOB_LIMIT=4;
    public static final int WILDFIRE_DELAY=60*20;
    private static final int MOB_WAVE_INTERVAL = 6 * 20;
    /** A small top chamber, separate from the unchanged historical dome geometry. */
    public static void upperChamber(VolumeWriter writer){
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
            writer.put(x,23,z,false);
            for(int y=24;y<=27;y++)writer.put(x,y,z,true);
        }
    }
    public static boolean canActivate(boolean creative,boolean spectator){return !spectator;}
    /** Preserve the complete 45-stage structure and loot sequence over the full runtime. */
    public static int historicalSecond(int elapsed){return Math.min(45,Math.max(0,elapsed)*45/DURATION);}
    public NetherReactorBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(PHASE,0));}
    @Override public MapCodec<NetherReactorBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(PHASE);}
    @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new ReactorEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type){
        return l.isClientSide?null:createTickerHelper(type,HistoricalContent.REACTOR_ENTITY.get(),ReactorEntity::tick);
    }
    /** 0=air, 1=cobble, 2=gold, 3=core; y is relative to the core. */
    public static int pattern(int x,int y,int z){
        if(y==-1)return Math.abs(x)==1&&Math.abs(z)==1?2:1;
        if(y==0)return x==0&&z==0?3:Math.abs(x)==1&&Math.abs(z)==1?1:0;
        return x==0||z==0?1:0;
    }
    public static boolean validHeight(int y,int min,int max){return y>=min+4&&y+31<max;}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(!canActivate(player.isCreative(),player.isSpectator()))return InteractionResult.PASS;
        if(level.isClientSide)return InteractionResult.SUCCESS;
        if(state.getValue(PHASE)!=0)return InteractionResult.CONSUME;
        var server=(ServerLevel)level;
        if(!validHeight(pos.getY(),level.getMinBuildHeight(),level.getMaxBuildHeight()))return message(player,"height");
        var footprint = new AABB(pos).inflate(8, 0, 8).expandTowards(0, -3, 0).expandTowards(0, 30, 0);
        if (!nearCore(player, pos)) return message(player, "unsafe_player");
        for (var p : server.players()) {
            if (!p.isSpectator() && footprint.intersects(p.getBoundingBox()) && !nearCore(p, pos))
                return message(player, "unsafe_player");
        }
        for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)for(int dz=-1;dz<=1;dz++){
            BlockState s=level.getBlockState(pos.offset(dx,dy,dz));int expected=pattern(dx,dy,dz);
            boolean ok=switch(expected){case 0->s.isAir();case 1->s.is(Blocks.COBBLESTONE)||s.is(ModBlocks.COBBLESTONE.get());case 2->s.is(Blocks.GOLD_BLOCK)||s.is(com.foam.relict.restoration.RestorationContent.GOLD.get());default->s.is(this);};
            if(!ok)return message(player,"pattern");
        }
        // Do not create partial spires at a world border or across unloaded chunks.
        for(int x=-8;x<=8;x+=16)for(int z=-8;z<=8;z+=16)
            if(!level.getWorldBorder().isWithinBounds(pos.offset(x,0,z))||!level.hasChunkAt(pos.offset(x,0,z)))return message(player,"border");
        // Validate the actual writes, including the hollow parts, before changing even the core.
        var check = new VolumeWriter() {
            boolean blocked;
            public void put(int x, int y, int z, boolean air) {
                if (!blocked) blocked = protectedBlock(level, pos.offset(x, y, z));
            }
        };
        dome(check);
        upperChamber(check);
        if (check.blocked) return message(player, "obstructed");
        if(level.getBlockEntity(pos) instanceof ReactorEntity reactor){reactor.activate(server);return message(player,"activated");}
        return InteractionResult.CONSUME;
    }
    private static boolean nearCore(Player player, BlockPos pos) {
        return Math.abs(player.getX() - (pos.getX() + .5)) <= 5
                && Math.abs(player.getZ() - (pos.getZ() + .5)) <= 5 && Math.abs(player.getY() - pos.getY()) <= 1;
    }
    private static boolean protectedBlock(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0;
    }
    private static InteractionResult message(Player p,String key){p.displayClientMessage(Component.translatable("message.relict.reactor." + key),true);return InteractionResult.CONSUME;}
    @FunctionalInterface public interface VolumeWriter {void put(int x,int y,int z,boolean air);}
    /** Reverse-checked PE buildDome / buildCrockedRoofVolume; original skew roofs, unscaled. */
    public static void dome(VolumeWriter b){
        for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++){
            b.put(x,-3,z,false);b.put(x,-2,z,false);b.put(x,3,z,false);
            for(int y=-1;y<=2;y++){
                if(Math.abs(x)==8||Math.abs(z)==8)b.put(x,y,z,false);
                else if(y>1||Math.abs(x)>1||Math.abs(z)>1)b.put(x,y,z,true);
            }
        }
        roof(b,false,4,8,1);roof(b,true,5,5,8);roof(b,false,11,3,14);
    }
    private static void roof(VolumeWriter b,boolean reverse,int base,int radius,int height){
        for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
            int top=(reverse?-x-z:x+z)/2+height+radius;
            for(int y=0;y<height+2*radius;y++)if(y<=top&&(Math.abs(x)==radius||Math.abs(z)==radius||y==top))b.put(x,base+y,z,false);
        }
    }
    public static final class ReactorEntity extends BlockEntity {
        private int progress;
        private boolean wildfireSpawned;
        private static final int[] WAVES={10,13,20,22,25,30,34,36,38,40};
        public ReactorEntity(BlockPos p,BlockState s){super(HistoricalContent.REACTOR_ENTITY.get(),p,s);}
        private void activate(ServerLevel level){
            progress=0;
            wildfireSpawned=false;
            level.setBlock(worldPosition,getBlockState().setValue(PHASE,1),3);
            dome((x,y,z,air)->level.setBlock(worldPosition.offset(x,y,z),air?Blocks.AIR.defaultBlockState():HistoricalContent.OLD_NETHERRACK.get().defaultBlockState(),2));
            upperChamber((x,y,z,air)->level.setBlock(worldPosition.offset(x,y,z),air?Blocks.AIR.defaultBlockState():HistoricalContent.OLD_NETHERRACK.get().defaultBlockState(),2));
            // The Old World shares the overworld clock. Avoid changing it under unrelated players.
            if ((level.dimension().equals(Level.OVERWORLD) || level.dimension().equals(com.foam.relict.world.OldWorldKeys.OLD_WORLD))
                    && level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)
                    && level.getServer().getPlayerList().getPlayers().stream().allMatch(p ->
                            p.isSpectator() || (p.level() == level && nearCore(p, worldPosition)))) {
                var clock = level.getServer().overworld();
                long now = clock.getDayTime();
                long dayTick = Math.floorMod(now, 24000);
                if (dayTick < 13000) clock.setDayTime(now + 18000 - dayTick);
            }
            setChanged();
        }
        @Override protected void saveAdditional(CompoundTag n,HolderLookup.Provider r){super.saveAdditional(n,r);n.putInt("Progress",progress);n.putInt("TimelineVersion",3);n.putBoolean("WildfireSpawned",wildfireSpawned);}
        @Override protected void loadAdditional(CompoundTag n, HolderLookup.Provider r) {
            super.loadAdditional(n, r);
            int previousDuration = switch (n.getInt("TimelineVersion")) {
                case 0, 1 -> 45 * 20;
                case 2 -> 90 * 20;
                default -> DURATION;
            };
            long elapsed = (long) n.getInt("Progress") * DURATION / previousDuration;
            progress = (int) Math.max(0, Math.min(DURATION, elapsed));
            wildfireSpawned = n.getBoolean("WildfireSpawned");
        }
        public static void tick(Level level,BlockPos pos,BlockState state,ReactorEntity core){
            if(state.getValue(PHASE)!=1)return;
            ServerLevel server=(ServerLevel)level;core.progress++;
            if(core.progress%20!=0)return;
            core.setChanged();
            if(core.progress>=WILDFIRE_DELAY&&!core.wildfireSpawned)core.spawnWildfire(server);
            if (core.progress % MOB_WAVE_INTERVAL == 0) core.spawnMobWave(server);
            for(var player:server.players())if(player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<24*24)
                player.displayClientMessage(Component.translatable("message.relict.reactor.remaining",Math.max(0,(DURATION-core.progress+19)/20)),true);
            int second=historicalSecond(core.progress);
            if(second==historicalSecond(core.progress-20)&&core.progress<DURATION)return;
            if(second>=2&&second<=4)core.glow(server,second-3,1);
            if(second>=7&&second<=9)core.glow(server,second-8,2);
            for(int i=0;i<WAVES.length;i++)if(WAVES[i]==second)core.dropLootWave(server,i+1);
            if(second>=43&&second<=45)core.solidify(server,44-second);
            if(core.progress>=DURATION){
                server.setBlock(pos,state.setValue(PHASE,2),3);core.breakSpire(server);
            }
        }
        private void glow(ServerLevel level,int y,int material){
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)if(pattern(x,y,z)==material){
                BlockPos p=worldPosition.offset(x,y,z);BlockState s=level.getBlockState(p);
                if(material==1&&(s.is(Blocks.COBBLESTONE)||s.is(ModBlocks.COBBLESTONE.get()))||material==2&&(s.is(Blocks.GOLD_BLOCK)||s.is(com.foam.relict.restoration.RestorationContent.GOLD.get())))
                    level.setBlock(p,HistoricalContent.GLOWING_OBSIDIAN.get().defaultBlockState(),3);
            }
        }
        private void solidify(ServerLevel level,int y){
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)if(x!=0||y!=0||z!=0) {
                BlockPos target = worldPosition.offset(x,y,z);
                if (!protectedBlock(level, target)) level.setBlock(target,Blocks.OBSIDIAN.defaultBlockState(),3);
            }
        }
        private Vec3 spawnPosition(ServerLevel l){double radius=3+l.random.nextFloat()*4,angle=l.random.nextDouble()*Math.PI*2;
            return new Vec3(worldPosition.getX()+.5+Math.sin(angle)*radius,worldPosition.getY()-1,worldPosition.getZ()+.5+Math.cos(angle)*radius);}
        private ItemStack resource(ServerLevel level) {
            return switch (level.random.nextInt(9)) {
                case 0 -> new ItemStack(HistoricalContent.OLD_SOUL_SAND.get(), 2);
                case 1 -> new ItemStack(HistoricalContent.OLD_QUARTZ.get(), 4);
                case 2 -> new ItemStack(ClassicExpansion.SUGAR_CANE.get());
                case 3 -> new ItemStack(RestorationContent.CACTUS.get());
                case 4 -> new ItemStack(HistoricalContent.OLD_NETHERRACK.get(), 3);
                case 5 -> new ItemStack(ModItems.ANCESTRAL_COAL.get());
                case 6 -> new ItemStack(ModItems.WHEAT_SEEDS.get());
                case 7 -> new ItemStack(ModItems.POTATO.get());
                default -> new ItemStack(ModItems.BREAD.get());
            };
        }
        private void dropLootWave(ServerLevel level,int wave){
            int items=wave<=3?15:Math.max(0,level.random.nextInt(wave>7?27:42)-(wave>7?2:4));
            for(int i=0;i<items;i++){Vec3 p=spawnPosition(level);ItemEntity drop=new ItemEntity(level,p.x,p.y,p.z,resource(level));drop.setPickUpDelay(10);level.addFreshEntity(drop);}
        }

        private void spawnMobWave(ServerLevel level) {
            if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
            var area = new AABB(worldPosition).inflate(9);
            int living = level.getEntitiesOfClass(HistoricalMobs.LivingPigman.class, area, Mob::isAlive).size();
            int zombies = level.getEntitiesOfClass(HistoricalMobs.Pigman.class, area, Mob::isAlive).size();
            int count = Math.min(MOB_LIMIT - living - zombies, 1 + level.random.nextInt(2));
            for (int i = 0; i < count; i++) {
                boolean neutral = living == 0 && level.random.nextInt(8) == 0;
                Mob mob = neutral ? HistoricalContent.LIVING_PIGMAN.get().create(level) : HistoricalContent.PIGMAN.get().create(level);
                if (mob != null && spawnAtRandomPoint(level, mob) && neutral) living++;
            }
        }

        private boolean spawnAtRandomPoint(ServerLevel level, Mob mob) {
            for (int attempt = 0; attempt < 8; attempt++) {
                Vec3 p = spawnPosition(level);
                BlockPos feet = BlockPos.containing(p);
                if (!level.hasChunkAt(feet) || !level.getWorldBorder().isWithinBounds(feet)) continue;
                mob.moveTo(p.x, p.y, p.z, level.random.nextFloat() * 360, 0);
                if (level.noCollision(mob) && level.getFluidState(feet).isEmpty()) return level.addFreshEntity(mob);
            }
            return false;
        }
        private void spawnWildfire(ServerLevel level){
            if(level.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL)return;
            BlockPos home=worldPosition.above(24);
            if(!level.hasChunkAt(home))return;
            if(!level.getEntitiesOfClass(Wildfire.class,new AABB(home).inflate(8),mob->mob.isAlive()&&mob.belongsTo(worldPosition)).isEmpty()){
                wildfireSpawned=true;setChanged();return;
            }
            var mob=HistoricalContent.WILDFIRE.get().create(level);
            if(mob==null)return;
            mob.moveTo(home.getX()+.5,home.getY(),home.getZ()+.5,0,0);mob.bindToReactor(worldPosition);
            // This callback runs on the server tick, not a world-generation worker.
            if(level.noCollision(mob)&&level.getFluidState(home).isEmpty()&&level.addFreshEntity(mob)){
                wildfireSpawned=true;setChanged();
            }
        }
        private void breakSpire(ServerLevel level){
            for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++)if(Math.abs(x)==8||Math.abs(z)==8)
                for(int y=-1;y<=3;y++)if(level.random.nextInt(3)==0)removeWall(level,x,y,z);
            brokenRoof(level,false,4,8,1);brokenRoof(level,true,5,5,8);brokenRoof(level,false,11,3,14);
        }
        private void brokenRoof(ServerLevel level,boolean reverse,int base,int radius,int height){
            for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++)if(Math.abs(x)==radius||Math.abs(z)==radius){
                int top=(reverse?-x-z:x+z)/2+height+radius;
                for(int y=0;y<height+2*radius&&y<=top;y++)if(level.random.nextInt(4)==0)removeWall(level,x,base+y,z);
            }
        }
        private void removeWall(ServerLevel level,int x,int y,int z){BlockPos p=worldPosition.offset(x,y,z);if(level.getBlockState(p).is(HistoricalContent.OLD_NETHERRACK.get()))level.setBlock(p,Blocks.AIR.defaultBlockState(),3);}
    }
}
