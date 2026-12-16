package local.midnight;

import java.io.*;
import java.util.Objects;
import io.github.manasmods.tensura.entity.monster.CharybdisEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Swim {
    public static final int FRAMES, COUNT;
    public static final String[] NAMES;
    private static final float[][] data,positions;
    public static final int[][] TRI;
    public static final int SIZE;
    private static final boolean[] lower;
    public static DataInputStream open(String id) {
        return new DataInputStream(new BufferedInputStream(Objects.requireNonNull(Swim.class.getResourceAsStream("/assets/midnight/"+id),id)));
    }
    static {
        try(var in=open("swim.bin")) {
            FRAMES=in.readInt();SIZE=3*in.readInt();COUNT=in.readInt();
            TRI=new int[COUNT][];lower=new boolean[SIZE];
            NAMES=new String[COUNT];
            for(int i=0;i<COUNT;i++) {
                NAMES[i]=new String(in.readNBytes(20),java.nio.charset.StandardCharsets.US_ASCII).trim();
                TRI[i]=new int[in.readInt()];
                for(int j=0;j<TRI[i].length;j++){
                    int v=TRI[i][j]=3*in.readInt();
                    if(NAMES[i].startsWith("jaw"))lower[v]=true;
                }
            }
            data=new float[FRAMES][3];
            for(var row:data) for(int j=0;j<row.length;j++) row[j]=in.readFloat();
            positions=new float[FRAMES][SIZE];
            try(var mesh=new DataInputStream(new BufferedInputStream(new java.util.zip.GZIPInputStream(open("midnight.mesh.gz"))))){
                if(mesh.readInt()*3!=SIZE || mesh.readInt()!=FRAMES)throw new IOException("Pose mismatch");
                for(int i=0;i<3;i++)mesh.skipNBytes(mesh.readInt()*16L);
                for(float[] row:positions){
                    for(int i=0;i<SIZE;i++)row[i]=mesh.readShort()/640f;
                    mesh.skipNBytes(SIZE);
                }
            }
        } catch(IOException ex) {throw new UncheckedIOException(ex);}
    }
    public final int a,b,action;
    public final float blend,scale,yaw,roll,jaw,age,stretch;
    private final double cy,sy,cr,sr;
    public Swim(CharybdisEntity e,float partial) {
        Motion m=(Motion)e;
        float phase=(Math.floorMod(e.level().getGameTime()+e.getId()*7L,120)+partial)*FRAMES/120f;
        a=Mth.floor(phase)%FRAMES; b=(a+1)%FRAMES; blend=phase-Mth.floor(phase);
        scale=e.getScale()/Math.max(.0625f,CharybdisEntity.MAX_SIZE)*(e.isBaby()?.5f:1f);
        yaw=-m.midnight$yaw(partial)*Mth.DEG_TO_RAD;
        float min=Float.POSITIVE_INFINITY,max=-min;
        for(int i=2;i<SIZE;i+=3){
            float z=Mth.lerp(blend,positions[a][i],positions[b][i]);
            min=Math.min(min,z);max=Math.max(max,z);
        }
        stretch=60f/(max-min);
        action=m.midnight$action();age=m.midnight$elapsed(partial);
        float t=Mth.clamp((age-3)/17f,0f,1f);
        roll=e.deathTime>0 ? (float)Math.PI*Mth.clamp((e.deathTime+partial)/39f,0,1) :
             action==Motion.ROLL && age<21 ? Mth.TWO_PI*t*t*(3-2*t):0;
        jaw=(action==Motion.ROAR && age<25)?.27f*Mth.sin(age*Mth.PI/25):
            (action==Motion.BITE && age<11)?.19f*Mth.sin(age*Mth.TWO_PI/11):0;
        cy=Math.cos(yaw);sy=Math.sin(yaw);cr=Math.cos(roll);sr=Math.sin(roll);
    }
    float at(int i){return Mth.lerp(blend,data[a][i],data[b][i]);}
    public Vec3 world(double x,double y,double z){
        double u=x*cr-(y-6.6)*sr,v=x*sr+(y-6.6)*cr+6.6;
        return new Vec3((u*cy+z*sy)*scale,v*scale,(z*cy-u*sy)*scale);
    }
    public Vec3 eye(){return world(at(0),at(1),at(2)*stretch);}
    // Identical sample, hinge and order of transforms to the rendered mesh.
    public void pose(double[] xyz, Vec3 origin){
        float[] p=positions[a],q=positions[b];
        float ca=Mth.cos(jaw),sa=Mth.sin(jaw);
        for(int i=0;i<SIZE;i+=3){
            float x=Mth.lerp(blend,p[i],q[i]),y=Mth.lerp(blend,p[i+1],q[i+1]),z=Mth.lerp(blend,p[i+2],q[i+2]);
            if(lower[i] && jaw!=0){
                float dy=y-1.6f,dz=z-10.2f;
                y=1.6f+ca*dy-sa*dz;z=10.2f+sa*dy+ca*dz;
            }
            z*=stretch;
            double u=x*cr-(y-6.6)*sr,v=x*sr+(y-6.6)*cr+6.6;
            xyz[i]=origin.x+(u*cy+z*sy)*scale;
            xyz[i+1]=origin.y+v*scale;
            xyz[i+2]=origin.z+(z*cy-u*sy)*scale;
        }
    }
    public void update(CharybdisEntity e,Segment[] parts,double[] xyz,float dt){
        pose(xyz,dt==1?e.position():e.getPosition(dt));
        for(int i=0;i<COUNT;i++)parts[i].place(xyz,TRI[i]);
    }
}


