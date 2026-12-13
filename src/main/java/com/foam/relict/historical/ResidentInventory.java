package com.foam.relict.historical;

import java.util.EnumSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;

/** Real finite storage, separate from worn equipment and legacy spawn provisions. */
public final class ResidentInventory extends SimpleContainer {
    public interface Carrier { ResidentInventory backpack(); }
    private final PathfinderMob owner;
    public ResidentInventory(PathfinderMob owner){super(27);this.owner=owner;}
    public void save(CompoundTag tag){tag.put("ResidentItems",createTag(owner.registryAccess()));}
    public void load(CompoundTag tag){fromTag(tag.getList("ResidentItems",10),owner.registryAccess());}
    public void storeOrDrop(ItemStack stack){var left=addItem(stack);if(!left.isEmpty())owner.spawnAtLocation(left);}
    public void dropAll(){for(int i=0;i<getContainerSize();i++){var stack=removeItemNoUpdate(i);if(!stack.isEmpty())owner.spawnAtLocation(stack);}}
    public int foodSlot(){for(int i=0;i<getContainerSize();i++){var props=getItem(i).getFoodProperties(owner);if(props!=null&&props.nutrition()>0)return i;}return -1;}
    public ItemStack takeFood(){int slot=foodSlot();return slot<0?ItemStack.EMPTY:removeItem(slot,1);}
    public boolean contains(Item item){for(int i=0;i<getContainerSize();i++)if(getItem(i).is(item))return true;return false;}
    public boolean consume(Item item){for(int i=0;i<getContainerSize();i++)if(getItem(i).is(item)){removeItem(i,1);return true;}return false;}
    public void pickup(ItemEntity item){
        if(item.isRemoved()||item.hasPickUpDelay()||item.getItem().isEmpty())return;
        var stack=item.getItem();var left=addItem(stack);int count=stack.getCount()-left.getCount();
        if(count<=0)return;
        owner.onItemPickup(item);owner.take(item,count);
        if(left.isEmpty())item.discard();else item.setItem(left);
    }
    public static final class GatherGoal extends Goal {
        private final PathfinderMob owner;private ItemEntity target;private int nextSearch,remaining,repath;
        public GatherGoal(PathfinderMob owner){this.owner=owner;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        private ResidentInventory bag(){return ((Carrier)owner).backpack();}
        private boolean peaceful(){return owner.getTarget()==null&&!owner.isSleeping()&&!owner.isUsingItem()&&!owner.isPassenger()&&net.neoforged.neoforge.event.EventHooks.canEntityGrief(owner.level(),owner);}
        private boolean valid(ItemEntity item){return item!=null&&item.isAlive()&&!item.hasPickUpDelay()&&owner.isWithinRestriction(item.blockPosition())&&bag().canAddItem(item.getItem());}
        @Override public boolean canUse(){
            if(!peaceful()||owner.tickCount<nextSearch)return false;nextSearch=owner.tickCount+40;target=null;
            var items=owner.level().getEntitiesOfClass(ItemEntity.class,owner.getBoundingBox().inflate(8,3,8),this::valid);
            items.sort(java.util.Comparator.comparingDouble(owner::distanceToSqr));
            for(var item:items){var path=owner.getNavigation().createPath(item,0);if(path!=null&&path.canReach()){target=item;break;}}
            return target!=null;
        }
        @Override public boolean canContinueToUse(){return peaceful()&&valid(target)&&remaining>0;}
        @Override public void start(){remaining=160;repath=0;}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public void tick(){remaining--;owner.getLookControl().setLookAt(target,30,30);if(repath--<=0){repath=20;if(!owner.getNavigation().moveTo(target,1))remaining=0;}}
        @Override public void stop(){owner.getNavigation().stop();target=null;}
    }
}
