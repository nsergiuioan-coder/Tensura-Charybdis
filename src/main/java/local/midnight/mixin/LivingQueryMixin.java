package local.midnight.mixin;

import java.util.List;
import java.util.function.Predicate;
import io.github.manasmods.tensura.entity.monster.CharybdisEntity;
import local.midnight.Segment;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Level.class)
public abstract class LivingQueryMixin {
    // AoE skills that ask only for living targets cannot see PartEntity.
    // Return the owning boss once when an outlying skin patch crosses the query.
    @Inject(method="getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V",at=@At("RETURN"))
    private <T extends Entity> void midnight$area(EntityTypeTest<Entity,T> type,AABB box,Predicate<? super T> filter,List<? super T> out,int limit,CallbackInfo ci){
        if(out.size()>=limit || !LivingEntity.class.isAssignableFrom(type.getBaseClass()) ||
            !type.getBaseClass().isAssignableFrom(CharybdisEntity.class))return;
        var level=(Level)(Object)this;
        for(var part:level.getPartEntities()){
            if(!(part instanceof Segment s))continue;
            var boss=s.getParent();
            if(s!=boss.getParts()[0] || !boss.isAlive() || out.contains(boss))continue;
            T target=type.tryCast(boss);
            if(target==null)continue;
            for(var patch:boss.getParts()){
                if(!patch.getBoundingBox().intersects(box))continue;
                if(filter.test(target))out.add(target);
                break;
            }
            if(out.size()>=limit)return;
        }
    }
}


