package local.midnight.mixin;

import local.midnight.*;
import io.github.manasmods.tensura.entity.monster.CharybdisEntity;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class DebugMixin {
    // F3+B shows cross-sections of the collision surface instead of the search tree.
    @Inject(method="renderHitbox",at=@At("HEAD"),cancellable=true)
    private static void midnight$surface(PoseStack stack,VertexConsumer lines,Entity e,float dt,float red,float green,float blue,CallbackInfo ci){
        if(!(e instanceof CharybdisEntity boss))return;
        ci.cancel();
        Swim swim=new Swim(boss,dt);
        double[] p=new double[Swim.SIZE];
        swim.pose(p,Vec3.ZERO);
        double spacing=Math.max(.08,1.8*swim.scale);
        for(int[] tri:Swim.TRI)for(int i=0;i<tri.length;i+=3)for(int axis=0;axis<3;axis++){
            int a=tri[i],b=tri[i+1],c=tri[i+2];
            if(p[a+axis]>p[b+axis]){int k=a;a=b;b=k;}
            if(p[b+axis]>p[c+axis]){int k=b;b=c;c=k;}
            if(p[a+axis]>p[b+axis]){int k=a;a=b;b=k;}
            double low=p[a+axis],high=p[c+axis];
            for(double h=Math.ceil(low/spacing)*spacing;h<high;h+=spacing){
                int u=h<p[b+axis]?a:b,v=u==a?b:c;
                double t=(h-low)/(high-low),s=(h-p[u+axis])/(p[v+axis]-p[u+axis]);
                float x=(float)(p[a]+t*(p[c]-p[a])),y=(float)(p[a+1]+t*(p[c+1]-p[a+1])),z=(float)(p[a+2]+t*(p[c+2]-p[a+2]));
                float X=(float)(p[u]+s*(p[v]-p[u])),Y=(float)(p[u+1]+s*(p[v+1]-p[u+1])),Z=(float)(p[u+2]+s*(p[v+2]-p[u+2]));
                float len=(float)Math.sqrt((X-x)*(X-x)+(Y-y)*(Y-y)+(Z-z)*(Z-z));
                if(len<.0001f)continue;
                float nx=(X-x)/len,ny=(Y-y)/len,nz=(Z-z)/len;
                int color=green>red?0xff40ff60:0xff68ffd8;
                lines.addVertex(stack.last(),x,y,z).setColor(color).setNormal(stack.last(),nx,ny,nz);
                lines.addVertex(stack.last(),X,Y,Z).setColor(color).setNormal(stack.last(),nx,ny,nz);
            }
        }
    }
}
