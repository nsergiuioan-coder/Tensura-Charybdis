package local.midnight;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import net.neoforged.bus.api.IEventBus;

@Mod("midnight")
public final class Midnight {
    public Midnight(IEventBus bus) {
        LogUtils.getLogger().info("Midnight: {} moving Charybdis hitboxes, {} swim samples", Swim.COUNT, Swim.FRAMES);
    }
}
