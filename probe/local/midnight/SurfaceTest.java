package local.midnight;

import io.github.manasmods.tensura.entity.monster.CharybdisEntity;
import net.minecraft.world.phys.*;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;
import java.util.function.Consumer;

public class SurfaceTest {
 public static void run(CharybdisEntity c,ServerPlayer p,Consumer<String> report){
   int ok=0,bad=0,air=0,areas=0;
   Set<String> seen=new TreeSet<>();
   for(var part:c.getParts()){
     SkinBox box=(SkinBox)part.getBoundingBox();
     double[] xyz=box.p;
     for(int k=0;k<box.tri.length;k+=3){
       Vec3 a=v(xyz,box.tri[k]),b=v(xyz,box.tri[k+1]),d=v(xyz,box.tri[k+2]);
       Vec3 center=a.add(b).add(d).scale(1/3.);
       Vec3 norm=b.subtract(a).cross(d.subtract(a)).normalize();
       if(norm.lengthSqr()<.9)continue;
       Vec3 from=center.add(norm.scale(.01)),to=center.subtract(norm.scale(.01));
       var clip=box.inflate(.3).clip(from,to);
       if(clip.isEmpty()||!box.intersects(new AABB(from,to).inflate(.01))){bad++;continue;}
       ok++;
       if(k==0){
         var vol=new AABB(from,to).inflate(.02);
         long found=c.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,vol).stream().filter(e->e==c).count();
         if(found==1)areas++;else bad++;
         var projectile=ProjectileUtil.getEntityHitResult(c.level(),p,from,to,vol,e->e.isPickable() && e instanceof Segment);
         if(projectile==null)bad++;
         var hit=ProjectileUtil.getEntityHitResult(p,from,to,new AABB(from,to).inflate(1),e->e.isPickable() && e instanceof Segment,4);
         if(hit==null || !(hit.getEntity() instanceof Segment))bad++;
         else seen.add(((Segment)part).section.replaceAll("[0-9]",""));
       }
     }
     Vec3 x=new Vec3(box.minX+.0001,box.minY+.0001,box.minZ+.0001);
     if(box.clip(x,x.add(.0001,.0001,.0001)).isEmpty())air++;
   }
   report.accept("ray hits="+ok+" failures="+bad+" rejected corners="+air+" living hits="+areas+" regions="+seen);
 }
 static Vec3 v(double[] p,int i){return new Vec3(p[i],p[i+1],p[i+2]);}
}


