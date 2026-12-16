package local.midnight.client;

import io.github.manasmods.tensura.registry.entity.MonsterEntityTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid="midnight",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class Client {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MonsterEntityTypes.CHARYBDIS.get(),MidnightRenderer::new);
    }
}
