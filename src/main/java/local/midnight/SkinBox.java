package local.midnight;

import java.util.Optional;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Spatial index node. A ray must actually meet a double-sided animated triangle.
 * Each patch is an open sheet, so a point inside its bounds is never an automatic hit.
 */
public final class SkinBox extends AABB {
    final double[] p;
    final int[] tri;
    SkinBox(double x,double y,double z,double X,double Y,double Z,double[] xyz,int[] faces){
        super(x-.002,y-.002,z-.002,X+.002,Y+.002,Z+.002);
        p=xyz;tri=faces;
    }
    @Override public boolean contains(Vec3 point){return false;}
    @Override public boolean contains(double x,double y,double z){return false;}
    // ProjectileUtil inflates target boxes before clipping. Keep the actual surface.
    @Override public AABB inflate(double margin){return margin>=0?this:super.inflate(margin);}

    @Override public Optional<Vec3> clip(Vec3 a,Vec3 b){
        double dx=b.x-a.x,dy=b.y-a.y,dz=b.z-a.z,nearest=Double.POSITIVE_INFINITY;
        for(int i=0;i<tri.length;i+=3){
            int va=tri[i],vb=tri[i+1],vc=tri[i+2];
            double x=p[va],y=p[va+1],z=p[va+2];
            double ex=p[vb]-x,ey=p[vb+1]-y,ez=p[vb+2]-z;
            double fx=p[vc]-x,fy=p[vc+1]-y,fz=p[vc+2]-z;
            double hx=dy*fz-dz*fy,hy=dz*fx-dx*fz,hz=dx*fy-dy*fx;
            double det=ex*hx+ey*hy+ez*hz;
            if(Math.abs(det)<1e-12) continue;
            double sx=a.x-x,sy=a.y-y,sz=a.z-z;
            double u=(sx*hx+sy*hy+sz*hz)/det;
            if(u< -1e-7 || u>1.0000001)continue;
            double qx=sy*ez-sz*ey,qy=sz*ex-sx*ez,qz=sx*ey-sy*ex;
            double v=(dx*qx+dy*qy+dz*qz)/det;
            if(v< -1e-7 || u+v>1.0000001)continue;
            double t=(fx*qx+fy*qy+fz*qz)/det;
            if(t>=0 && t<=1 && t<nearest)nearest=t;
        }
        return Double.isFinite(nearest)?Optional.of(a.lerp(b,nearest)):Optional.empty();
    }
    // Skin vs a volume query. Test all thirteen separating axes.
    @Override public boolean intersects(AABB box){
        if(!super.intersects(box))return false;
        Vec3 m=box.getCenter(),r=new Vec3(box.getXsize()/2,box.getYsize()/2,box.getZsize()/2);
        for(int i=0;i<tri.length;i+=3){
            int x=tri[i],y=tri[i+1],z=tri[i+2];
            if(beyond(x,y,z,box.minX,box.maxX)||beyond(x+1,y+1,z+1,box.minY,box.maxY)||beyond(x+2,y+2,z+2,box.minZ,box.maxZ))continue;
            Vec3 a=relative(x,m),b=relative(y,m),c=relative(z,m);
            Vec3 ab=b.subtract(a),bc=c.subtract(b),ca=a.subtract(c);
            if(separated(ab.cross(bc),a,b,c,r))continue;
            if(!edge(ab,a,b,c,r)&&!edge(bc,a,b,c,r)&&!edge(ca,a,b,c,r))return true;
        }
        return false;
    }
    private boolean beyond(int x,int y,int z,double min,double max){
        return p[x]<min&&p[y]<min&&p[z]<min || p[x]>max&&p[y]>max&&p[z]>max;
    }
    private Vec3 relative(int i,Vec3 m){return new Vec3(p[i]-m.x,p[i+1]-m.y,p[i+2]-m.z);}
    private static boolean edge(Vec3 e,Vec3 a,Vec3 b,Vec3 c,Vec3 r){
        return separated(new Vec3(0,e.z,-e.y),a,b,c,r)||separated(new Vec3(-e.z,0,e.x),a,b,c,r)||separated(new Vec3(e.y,-e.x,0),a,b,c,r);
    }
    private static boolean separated(Vec3 axis,Vec3 a,Vec3 b,Vec3 c,Vec3 r){
        double extent=Math.abs(axis.x)*r.x+Math.abs(axis.y)*r.y+Math.abs(axis.z)*r.z;
        double x=axis.dot(a),y=axis.dot(b),z=axis.dot(c);
        return (x>extent&&y>extent&&z>extent)||(x< -extent&&y< -extent&&z< -extent);
    }
}
