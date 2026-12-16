package local.midnight.client;

import local.midnight.*;
import java.io.*;
import java.util.zip.GZIPInputStream;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import io.github.manasmods.tensura.entity.monster.CharybdisEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import io.github.manasmods.tensura.client.entity.monster.CharybdisRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;


public final class MidnightRenderer extends EntityRenderer<CharybdisEntity> {
    static ResourceLocation texture(String name){return ResourceLocation.fromNamespaceAndPath("midnight","textures/entity/"+name+".png");}
    static final ResourceLocation[] MAPS={texture("skin"),texture("ridge"),texture("white")};
    record Corner(int index,float u,float v,int flags,int color){}
    static final Corner[][] groups=new Corner[3][];
    static final float[][] pos,norm;
    static final int size;
    static {
        try(var in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(Swim.open("midnight.mesh.gz"))))){
            size=in.readInt()*3;int count=in.readInt();
            if(count!=Swim.FRAMES)throw new IOException("Wrong number of swim frames");
            for(int g=0;g<groups.length;g++){
                var list=groups[g]=new Corner[in.readInt()];
                for(int i=0;i<list.length;i++){
                    int j=in.readInt()*3;float u=in.readFloat(),v=in.readFloat();int flags=in.readUnsignedByte();
                    int rgb=0xff000000|in.readUnsignedByte()<<16|in.readUnsignedByte()<<8|in.readUnsignedByte();
                    list[i]=new Corner(j,u,v,flags,rgb);
                }
            }
            pos=new float[count][size];norm=new float[count][size];
            for(int f=0;f<count;f++){
                for(int j=0;j<size;j++)pos[f][j]=in.readShort()/640f;
                for(int j=0;j<size;j++)norm[f][j]=in.readByte()/127f;
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        com.mojang.logging.LogUtils.getLogger().info("Midnight renderer ready, {} vertices and {} poses",size/3,pos.length);
    }
    final float[] xyz=new float[size],normal=new float[size];
    public MidnightRenderer(EntityRendererProvider.Context ctx){super(ctx);shadowRadius=5;}
    @Override public ResourceLocation getTextureLocation(CharybdisEntity e){return MAPS[0];}
    @Override public void render(CharybdisEntity boss,float yaw,float dt,PoseStack ps,MultiBufferSource buffers,int light){
        Swim move=new Swim(boss,dt);
        if(!boss.isInvisibleTo(Minecraft.getInstance().player)){
            ps.pushPose();
            ps.mulPose(Axis.YP.rotation(move.yaw));
            ps.scale(move.scale,move.scale,move.scale*move.stretch);
            ps.translate(0,6.6,0);ps.mulPose(Axis.ZP.rotation(move.roll));ps.translate(0,-6.6,0);
            for(int j=0;j<size;j++){
                xyz[j]=Mth.lerp(move.blend,pos[move.a][j],pos[move.b][j]);
                normal[j]=Mth.lerp(move.blend,norm[move.a][j],norm[move.b][j]);
            }
            float ca=Mth.cos(move.jaw),sa=Mth.sin(move.jaw);
            int overlay=OverlayTexture.pack(0,boss.hurtTime>0||boss.deathTime>0);
            int bodyLight=LightTexture.pack(Math.max(8,LightTexture.block(light)),LightTexture.sky(light));

            for(int g=0;g<3;g++){
                var vc=buffers.getBuffer(RenderType.entityCutoutNoCull(MAPS[g]));
                Corner[] corners=groups[g];
                for(int i=0;i<corners.length;i++){
                    Corner p=corners[i];int j=p.index;
                    float x=xyz[j],y=xyz[j+1],z=xyz[j+2],nx=normal[j],ny=normal[j+1],nz=normal[j+2];
                    if(p.flags==2 && move.jaw!=0){
                        float dy=y-1.6f,dz=z-10.2f;
                        y=1.6f+ca*dy-sa*dz;z=10.2f+sa*dy+ca*dz;
                        float old=ny;ny=ca*ny-sa*nz;nz=sa*old+ca*nz;
                    }
                    int rgb=p.color;
                    int l=p.flags==1 ? LightTexture.FULL_BRIGHT : bodyLight;
                    // Entity render types use quads. Collapse the fourth vertex onto the third.
                    for(int n=i%3==2?2:1;n>0;n--)
                        vc.addVertex(ps.last(),x,y,z).setColor(rgb).setUv(p.u,p.v).setOverlay(p.flags==1?OverlayTexture.NO_OVERLAY:overlay).setLight(l).setNormal(ps.last(),nx,ny,nz);
                }
            }
            ps.popPose();
        }
        if(!boss.getBeamTarget().equals(BlockPos.ZERO)){
            float radius=CharybdisEntity.MAX_SIZE;
            CharybdisRenderer.renderBeam(boss,dt,ps,buffers,LightTexture.FULL_BRIGHT,2.5f*radius,189,75,75,255);
            CharybdisRenderer.renderBeam(boss,dt,ps,buffers,LightTexture.FULL_BRIGHT,4f*radius,62,1,61,155);
        }
        super.render(boss,yaw,dt,ps,buffers,light);
    }
}






