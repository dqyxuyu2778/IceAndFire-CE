package com.iafenvoy.iceandfire.compat.dragonlink;


import java.util.*;
public final class OfflineCheck {
    static int count;
    static void ok(boolean value) { if (!value) throw new AssertionError("Check "+count); count++; }
    static Map<String,Long> in=Map.of("iron",1L,"fire_blood",1L,"fire",1000L),out=Map.of("fire_steel",1L);
    static boolean push(String type, boolean inserted, boolean busy, boolean online, Map<String,Long> encoded, Map<String,Long> actual, Map<String,Long> result) {
        return ExactBatch.accepts(type,"fire",inserted,busy,online,in,encoded,actual,out,result);
    }
    public static void main(String[] args) {
        ok(push("fire",true,false,true,in,in,out));
        ok(!push("ice",true,false,true,in,in,out));
        ok(!push(null,true,false,true,in,in,out));
        ok(!push("fire",false,false,true,in,in,out));
        ok(!push("fire",true,true,true,in,in,out));
        ok(!push("fire",true,false,false,in,in,out));
        for (var key : in.keySet()) for (long n : new long[] {-1,0,1,2,999,1000,1001,Long.MAX_VALUE}) {
            var m=new HashMap<>(in);
            if (n==0) m.remove(key); else m.put(key,n);
            var immutable=Map.copyOf(m);
            ok(push("fire",true,false,true,m,in,out) == in.equals(m));
            ok(push("fire",true,false,true,in,m,out) == in.equals(m));
            ok(push("fire",true,false,true,m,m,out) == in.equals(m));
            ok(immutable.equals(m));
        }
        var extra=new HashMap<>(in);
        extra.put("ice_blood",1L);
        ok(!push("fire",true,false,true,extra,extra,out));
        ok(!push("fire",true,false,true,in,in,Map.of("ice_steel",1L)));
        ok(!push("fire",true,false,true,in,in,Map.of("fire_steel",2L)));
        ok(!push("fire",true,false,true,in,in,Map.of("fire_steel",1L,"bottle",1L)));
        var merged=new HashMap<String,Long>();ExactBatch.add(merged,"fire",600);ExactBatch.add(merged,"fire",400);
        ok(merged.get("fire")==1000);
        try {ExactBatch.add(merged,"fire",Long.MAX_VALUE);throw new AssertionError("overrun");}catch(ArithmeticException expected){count++;}
        for(int stage=1;stage<=5;stage++)for(int room=0;room<=6;room++)for(int ae=0;ae<=95;ae++)for(int real=0; real<6; real++){
            final int allowed=room, power=ae, accepted=real;
            double[] paid={0};
            long moved=ExactBatch.transfer(stage,n->Math.min(n,allowed),v->Math.min(v,power),v->paid[0]+=v,n->Math.min(n,accepted),v->paid[0]-=v);
            ok(moved==Math.min(Math.min(allowed,stage),Math.min(accepted,power/16)));
            ok(paid[0]==moved*16);
        }
        double[] paid={0};
        ok(ExactBatch.transfer(5,n->n,v->v,v->paid[0]+=31,n->n,v->paid[0]-=v)==1 && paid[0]==16);
        for(int i=0;i<4;i++)for(int j=0;j<4;j++){
            int inlet=i,port=j;
            ForgeShape.Read a=(x,y,z)->{
                if(x*y*z!=0)return ForgeShape.Part.CORNER;
                if(x==0&&y==0&&z==0)return ForgeShape.Part.CORE;
                if(y==0&&Math.abs(x)+Math.abs(z)==1) {
                    int face=x==-1?0:x==1?1:z==-1?2:3;
                    if(face==inlet)return ForgeShape.Part.BREATH;
                    if(face==port)return ForgeShape.Part.INTERFACE;
                }
                return ForgeShape.Part.WALL;
            };
            ok(ForgeShape.valid(a)==(inlet!=port));
            for(int b=0;b<27;b++){
                final int which=b;
                ok(!ForgeShape.valid((x,y,z)->x+1+3*(y+1)+9*(z+1)==which?ForgeShape.Part.OTHER:a.at(x,y,z)));
            }
        }
        System.out.println("OfflineCheck passed "+count+" assertions on the live transaction/shape helpers");
    }
}
