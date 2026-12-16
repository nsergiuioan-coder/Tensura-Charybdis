package local.midnight;

import com.mojang.logging.LogUtils;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import io.github.manasmods.tensura.entity.monster.*;
import io.github.manasmods.tensura.entity.magic.misc.PrimedCharybdisCoreEntity;
import io.github.manasmods.tensura.entity.projectile.magic.TempestScaleEntity;
import java.util.*;

@EventBusSubscriber(modid="midnight")
public final class Showcase {
    private static String demo;
    private static boolean placed;
    @SubscribeEvent public static void open(ClientTickEvent.Post event){
        Minecraft mc=Minecraft.getInstance();
        if(demo!=null || !(mc.screen instanceof TitleScreen title) || mc.getOverlay()!=null)return;
        demo="Midnight Flight "+System.currentTimeMillis();
        var settings=new LevelSettings(demo,GameType.CREATIVE,false,Difficulty.NORMAL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(demo,settings,new WorldOptions(424242L,false,false),regs->regs.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(),title);
    }
    @SubscribeEvent public static void start(ServerTickEvent.Post event){
        var s=event.getServer();
        if(placed || demo==null || !demo.equals(s.getWorldData().getLevelName()) || s.getPlayerList().getPlayers().isEmpty())return;
        placed=true;
        var level=s.overworld();ServerPlayer p=s.getPlayerList().getPlayers().getFirst();
        level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(false,s);
        p.getAbilities().flying=true;p.onUpdateAbilities();
        p.teleportTo(-45,98,37);
        p.lookAt(EntityAnchorArgument.Anchor.EYES,new Vec3(0,89,0));
        var core=new PrimedCharybdisCoreEntity(level,0,82,0);core.setFuse(30);level.addFreshEntity(core);
        LogUtils.getLogger().info("Midnight demo ready in {}",demo);
    }
    @SubscribeEvent public static void spawned(EntityJoinLevelEvent e){
        if(e.getEntity() instanceof CharybdisEntity c)
            LogUtils.getLogger().info("Midnight demo Charybdis, client={}, parts={}",e.getLevel().isClientSide,c.getParts().length);
    }
}
