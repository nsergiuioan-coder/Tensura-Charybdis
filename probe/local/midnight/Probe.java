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
public class Probe {
    static boolean starting,debugShot,beamShot; static int t; static volatile boolean shot,done;
    static int fish,scales,beamTicks; static CharybdisEntity c; static LivingEntity victim;
    static final org.slf4j.Logger LOG=LogUtils.getLogger();
    static void report(String s){LOG.info("[MidnightQA] "+s);}
    @SubscribeEvent public static void join(EntityJoinLevelEvent e) {
        if(e.getLevel().isClientSide)return;
        if(e.getEntity() instanceof CharybdisEntity boss){c=boss;report("boss created: "+boss.getType()+" parts="+boss.getParts().length);}
        if(e.getEntity() instanceof MegalodonEntity)fish++;
        if(e.getEntity() instanceof TempestScaleEntity)scales++;
        if(e.getEntity().getClass().getName().contains("TensuraFallingBlock"))report("core falling: "+e.getEntity());
    }
    @SubscribeEvent public static void client(ClientTickEvent.Post event){
        Minecraft mc=Minecraft.getInstance();
        if(!starting && mc.screen instanceof TitleScreen title && mc.getOverlay()==null){
            starting=true;report("title screen");
            var rules=new GameRules();
            String name="QA"+System.currentTimeMillis();
            var settings=new LevelSettings(name,GameType.CREATIVE,false,Difficulty.NORMAL,true,rules,WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(name,settings,new WorldOptions(424242L,false,false),regs->regs.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(),title);
        }
        if(mc.level!=null && mc.player!=null && t>10){
            if(t>85 && t<185 && mc.screen!=null)mc.setScreen(null);
            if(t<165)mc.options.hideGui=true;
            if(t>=143 && t<161)mc.getEntityRenderDispatcher().setRenderHitBoxes(true);
            if(t>=161 && t<165)mc.getEntityRenderDispatcher().setRenderHitBoxes(false);
            if(t>=154 && !debugShot){debugShot=true;Screenshot.grab(mc.gameDirectory,"surface.png",mc.getMainRenderTarget(),msg->report(msg.getString()));}
            if(t>175 && !beamShot && mc.screen==null)for(Entity e:mc.level.entitiesForRendering())if(e instanceof CharybdisEntity boss && !boss.getBeamTarget().equals(net.minecraft.core.BlockPos.ZERO)){if(++beamTicks<6)break;beamShot=true;Screenshot.grab(mc.gameDirectory,"native-ray.png",mc.getMainRenderTarget(),msg->report(msg.getString()));}
            if(t>138 && !shot){
                for(Entity e:mc.level.entitiesForRendering()) if(e instanceof CharybdisEntity boss){
                    var renderer=mc.getEntityRenderDispatcher().getRenderer(boss);
                    report("client renderer="+renderer.getClass()+" parts="+mc.level.getPartEntities().size()+" scale="+boss.getScale());
                    if(t>138){
                        shot=true;
                        Screenshot.grab(mc.gameDirectory,"boss-test.png",mc.getMainRenderTarget(),msg->report(msg.getString()));
                    }
                    break;
                }
            }
        }
        if(done){report("Test complete, closing test client");mc.stop();}
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event){
        var s=event.getServer();if(s.getPlayerList().getPlayers().isEmpty())return;
        ServerPlayer p=s.getPlayerList().getPlayers().getFirst();ServerLevel level=s.overworld(); t++;
        if(t==1){
            report("world started");
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,s);
            level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(false,s);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying=true;p.onUpdateAbilities();
            p.teleportTo(-43,103,34);
            p.lookAt(EntityAnchorArgument.Anchor.EYES,new Vec3(0,89,0));
        }
        if(t==6){
            var core=new PrimedCharybdisCoreEntity(level,0,82,0);core.setFuse(3);level.addFreshEntity(core);report("core primed");
        }
        if(t%40==0)report("tick "+t+" boss "+(c==null?"missing":c.getHealth()+" hp scale="+c.getScale()+" pos="+c.position())+" sharks="+fish+" scales="+scales);
        if(c==null){if(t>190)done=true;return;}
        if(t<165){
            c.setYRot(0);c.yBodyRot=0;c.setYHeadRot(0);c.setDeltaMovement(Vec3.ZERO);
            c.setNoAi(true);p.lookAt(EntityAnchorArgument.Anchor.EYES,c.position().add(0,6,0));
        }
        if(t==116){
            SurfaceTest.run(c,p,Probe::report);
            var parts=c.getParts();
            report("hp max="+c.getMaxHealth()+" attack="+c.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)+" armor="+c.getArmorValue());
            for(int i=0;i<parts.length;i++){
                var x=(Segment)parts[i];
                if(level.getEntityOrPart(x.getId())!=x) report("FAIL part id "+i);
                if(i==0 || i==Swim.COUNT-1){
                    report("immune="+c.isInvulnerableTo(p.damageSources().playerAttack(p))+" pick="+x.isPickable()+" inv="+x.isInvulnerableTo(p.damageSources().playerAttack(p))+" active="+c.getActiveEffects());c.invulnerableTime=0;float hp=c.getHealth();boolean hurt=x.hurt(p.damageSources().playerAttack(p),800);
                    report("hit "+x.section+" "+hurt+" delta="+(hp-c.getHealth())+" bounds "+x.getBoundingBox());
                }
            }
            for(var src:List.of(p.damageSources().playerAttack(p),p.damageSources().generic(),p.damageSources().magic(),p.damageSources().fellOutOfWorld())){
               c.invulnerableTime=0;c.setHealth(c.getMaxHealth());boolean ok=c.hurt(src,300);
               report("control "+src+" "+ok+" delta="+(c.getMaxHealth()-c.getHealth()));
               c.invulnerableTime=0;c.setHealth(c.getMaxHealth());ok=parts[0].hurt(src,300);
               report("via mesh "+src+" "+ok+" delta="+(c.getMaxHealth()-c.getHealth()));
            }
            c.setHealth(c.getMaxHealth());
        }
        if(t==163 || t==251 || t==525 || t==725){
            SurfaceTest.run(c,p,Probe::report);
            var expected=new double[Swim.SIZE];new Swim(c,1).pose(expected,c.position());
            double[] actual=((SkinBox)c.getParts()[0].getBoundingBox()).p;
            double error=0;for(int i=0;i<actual.length;i++)error=Math.max(error,Math.abs(actual[i]-expected[i]));
            report("live mesh deviation="+error+" yaw="+c.yBodyRot+" tick="+t);
        }
        if(t==165){
            victim=EntityType.RAVAGER.create(level);victim.moveTo(6,84,34);victim.setNoGravity(true);((Mob)victim).setNoAi(true);level.addFreshEntity(victim);
            c.setNoAi(false);
        }
        if(t>=165 && t<775 && victim!=null){
            if(!victim.isAlive()){victim=EntityType.RAVAGER.create(level);victim.moveTo(6,84,34);victim.setNoGravity(true);((Mob)victim).setNoAi(true);level.addFreshEntity(victim);}victim.setHealth(victim.getMaxHealth());net.tslat.smartbrainlib.util.BrainUtils.setTargetOfEntity(c,victim);c.setTarget(victim); if(t%80==0)report("target="+c.getTarget()+" attack="+c.canAttack(victim)+" ai="+c.isNoAi()+" tame="+c.isTame()+" move="+((Motion)c).midnight$action());c.setDeltaMovement(Vec3.ZERO);
            if(t>=237 && t<420)c.setHealth(c.getMaxHealth()*.5f);
            if(t>=420)c.setHealth(c.getMaxHealth()*.2f);
            if(t==770)report("encounter state="+c.getPersistentData().getInt("midnight.calls")+" spawned="+fish);
        }
        if(t==780){report("death check");c.kill();}
        if(t==832)report("boss removed="+c.isRemoved()+" parts remaining="+level.getPartEntities().size());
        if(t>=840)done=true;
    }
}









