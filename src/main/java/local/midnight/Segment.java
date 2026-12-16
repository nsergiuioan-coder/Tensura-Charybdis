package local.midnight;

import io.github.manasmods.tensura.entity.monster.CharybdisEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.entity.PartEntity;

public final class Segment extends PartEntity<CharybdisEntity> {
    public final String section;
    private EntityDimensions dimensions = EntityDimensions.scalable(1,1);
    public Segment(CharybdisEntity parent,String name) {
        super(parent);
        section=name;
    }
    void place(double[] p,int[] triangles){
        double x=Double.POSITIVE_INFINITY,y=x,z=x,X=-x,Y=-x,Z=-x;
        for(int i:triangles){
            x=Math.min(p[i],x); y=Math.min(p[i+1],y); z=Math.min(p[i+2],z);
            X=Math.max(p[i],X); Y=Math.max(p[i+1],Y); Z=Math.max(p[i+2],Z);
        }
        setOldPosAndRot();
        dimensions=EntityDimensions.scalable((float)Math.max(X-x,Z-z),(float)(Y-y));
        setPos((x+X)*.5,y,(z+Z)*.5);
        setBoundingBox(new SkinBox(x,y,z,X,Y,Z,p,triangles));
    }
    @Override public EntityDimensions getDimensions(Pose p){return dimensions;}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){}
    @Override protected void readAdditionalSaveData(CompoundTag t){}
    @Override protected void addAdditionalSaveData(CompoundTag t){}
    @Override public boolean shouldBeSaved(){return false;}
    @Override public boolean isPickable(){return getParent().isAlive() && getBoundingBox() instanceof SkinBox;}
    @Override public boolean is(Entity other){return other==this || other==getParent();}
    @Override public boolean isAlliedTo(Entity other){return getParent().isAlliedTo(other);}
    @Override public ItemStack getPickResult(){return getParent().getPickResult();}
    @Override public boolean hurt(DamageSource source,float amount) {
        var boss=getParent();
        return boss.isAlive() && source.getEntity()!=boss && !isInvulnerableTo(source) && boss.hurt(source,amount);
    }
    @Override public InteractionResult interact(Player player,InteractionHand hand){
        return getParent().interact(player,hand);
    }
}


