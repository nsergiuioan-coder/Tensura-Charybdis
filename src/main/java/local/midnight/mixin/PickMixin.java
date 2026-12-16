package local.midnight.mixin;

import local.midnight.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class PickMixin {
    @Inject(method="pick(F)V",at=@At("HEAD"))
    private void midnight$pick(float dt,CallbackInfo ci){
        var level=Minecraft.getInstance().level;
        if(level==null)return;
        for(var part:level.getPartEntities())if(part instanceof Segment s && s==s.getParent().getParts()[0])
            ((Motion)s.getParent()).midnight$fit(dt);
    }
}
