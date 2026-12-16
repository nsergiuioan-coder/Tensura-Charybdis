package local.midnight.mixin;

import local.midnight.*;
import io.github.manasmods.tensura.entity.monster.CharybdisEntity;
import io.github.manasmods.tensura.entity.template.TensuraMountEntity;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.*;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import io.github.manasmods.tensura.ability.TensuraSkill;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.neoforged.neoforge.entity.PartEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=CharybdisEntity.class,remap=false)
public abstract class BossMixin extends TensuraMountEntity implements Motion,GeoEntity {
    protected BossMixin(EntityType<? extends TensuraMountEntity> type,Level level){super(type,level);}
    @Unique private double[] midnight$surface;
    @Unique private Segment[] midnight$parts;
    @Unique private int midnight$move;
    @Unique private int midnight$start;
    @Unique private static final EntityDataAccessor<Float> MIDNIGHT_YAW=SynchedEntityData.defineId(CharybdisEntity.class,EntityDataSerializers.FLOAT);
    @Unique private float midnight$lastYaw;
    @Unique private float midnight$yaw;
    @Inject(method="defineSynchedData",at=@At("RETURN"))
    private void midnight$define(SynchedEntityData.Builder b,CallbackInfo ci){b.define(MIDNIGHT_YAW,0f);}
    @Override public float midnight$yaw(float dt){
        if(!level().isClientSide)return yBodyRot;
        return net.minecraft.util.Mth.rotLerp(dt,midnight$lastYaw,midnight$yaw);
    }
    @Override public void midnight$fit(float dt){
        var boss=(CharybdisEntity)(Object)this;
        new Swim(boss,dt).update(boss,midnight$parts,midnight$surface,dt);
    }
    @Unique private int midnight$nextWave;
    @Shadow private void summonMegalodons(int minRadius,int maxRadius){throw new AssertionError();}

    @Inject(method="<init>",at=@At("RETURN"))
    private void midnight$init(CallbackInfo ci){
        var boss=(CharybdisEntity)(Object)this;
        midnight$surface=new double[Swim.SIZE];
        midnight$parts=new Segment[Swim.COUNT];
        for(int i=0;i<midnight$parts.length;i++) midnight$parts[i]=new Segment(boss,Swim.NAMES[i]);
        setId(ENTITY_COUNTER.getAndAdd(1+midnight$parts.length)+1);
    }
    // Only the moving skin is selectable. The parent still controls navigation.
    @Override public boolean isPickable(){return false;}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(40*getScale());}
    @Override public boolean isWithinMeleeAttackRange(LivingEntity target){
        if(super.isWithinMeleeAttackRange(target))return true;
        if(midnight$parts!=null) {
            AABB reach=target.getBoundingBox().inflate(1.25*getScale());
            for(Segment p:midnight$parts)if((p.section.startsWith("jaw") || p.section.startsWith("face")) && p.getBoundingBox().intersects(reach))return true;
        }
        return false;
    }
    @Override public boolean isMultipartEntity(){return midnight$parts!=null;}
    @Override public PartEntity<?>[] getParts(){return midnight$parts;}
    @Override public void setId(int id){
        super.setId(id);
        if(midnight$parts!=null)for(int i=0;i<midnight$parts.length;i++)midnight$parts[i].setId(id+i+1);
    }
    @Override public int midnight$action(){return midnight$move;}
    @Override public float midnight$elapsed(float partial){return tickCount-midnight$start+partial;}
    @Override public void midnight$cue(int action){
        midnight$move=action;midnight$start=tickCount;
        if(!level().isClientSide)level().broadcastEntityEvent(this,(byte)(100+action));
    }
    @Override public void handleEntityEvent(byte id){
        if(id>=101 && id<=105){midnight$move=id-100;midnight$start=tickCount;}
        else super.handleEntityEvent(id);
    }
    @Override public void triggerAnim(String controller,String action){
        GeoEntity.super.triggerAnim(controller,action);
        int event=switch(action){
            case "bite" -> Motion.BITE; case "scale" -> Motion.SCALES;
            case "roar" -> Motion.ROAR; case "roll" -> Motion.ROLL; case "beam" -> Motion.BEAM;
            default -> 0;
        };
        if(event!=0)midnight$cue(event);
    }
    @Inject(method="getBeamStartOffset",at=@At("HEAD"),cancellable=true)
    private void midnight$origin(CallbackInfoReturnable<Vec3> ci){
        // Native rayDamage adds the offset to getEyePosition, not the feet.
        Vec3 eye=new Swim((CharybdisEntity)(Object)this,1).eye();
        ci.setReturnValue(level().isClientSide ? eye : eye.subtract(0,getEyeHeight(),0));
    }
    @Inject(method="canSummonMegalodons",at=@At("HEAD"),cancellable=true)
    private void midnight$wavesOnly(CallbackInfoReturnable<Boolean> ci){
        // The phased schedule calls Tensura's own summoning routine.
        if(!isTame())ci.setReturnValue(false);
    }
    @Inject(method="summonMegalodons",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V",shift=At.Shift.AFTER))
    private void midnight$count(int min,int max,CallbackInfo ci){
        if(isTame())return;
        int n=getPersistentData().getInt("midnight.calls")+1;
        getPersistentData().putInt("midnight.calls",n);
        ((CharybdisEntity)(Object)this).setMegalodonSummon(Math.max(0,13-n));
    }
    // Charybdis.tick returns early once growth is complete. Cover every exit.
    @Inject(method="tick",at=@At("RETURN"))
    private void midnight$swim(CallbackInfo ci){
        var boss=(CharybdisEntity)(Object)this;
        if(level().isClientSide){
            midnight$lastYaw=midnight$yaw;
            midnight$yaw=entityData.get(MIDNIGHT_YAW);
            if(tickCount<2)midnight$lastYaw=midnight$yaw;
        }else entityData.set(MIDNIGHT_YAW,yBodyRot);
        midnight$fit(1);
        if(!(level() instanceof ServerLevel server) || !isAlive() || isTame() || isNoAi())return;
        LivingEntity foe=getTarget();
        if(foe==null || !foe.isAlive() || !canAttack(foe) || distanceToSqr(foe)>128*128)return;
        var state=getPersistentData();
        float hp=getHealth()/getMaxHealth();
        int allowance=Math.max(state.getInt("midnight.allowance"),hp<=.33f?13:hp<=.67f?7:3);
        state.putInt("midnight.allowance",allowance);
        int called=state.getInt("midnight.calls");
        if(called>=allowance || tickCount<midnight$nextWave || !boss.getBeamTarget().equals(BlockPos.ZERO))return;
        if((midnight$move==Motion.BEAM && midnight$elapsed(0)<44) ||
           (midnight$move==Motion.ROLL && midnight$elapsed(0)<21))return;
        if(called==0 || called==3 || called==7)triggerAnim("miscController","roar");
        server.playSound(null,boss,TensuraSoundEvents.GENERIC_CAST.get(),TensuraSkill.ABILITY_SOUND,10f,.95f+random.nextFloat()*.1f);
        int min=10+5*(called%3);
        summonMegalodons(min,min+5);
        midnight$nextWave=tickCount+24;
    }
}
