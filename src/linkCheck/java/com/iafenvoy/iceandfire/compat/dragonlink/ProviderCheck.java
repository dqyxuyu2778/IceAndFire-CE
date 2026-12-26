package com.iafenvoy.iceandfire.compat.dragonlink;

import java.util.SplittableRandom;
import java.util.ArrayDeque;
import java.util.Objects;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import net.minecraft.core.Direction;

/** JVM-only: no Minecraft instance, world, or loader launched. */
public final class ProviderCheck {
    private static int tests;
    private static void check(boolean yes) {
        if (!yes) throw new AssertionError("check " + tests);
        ++tests;
    }
    private static final class TestBatch extends ForgeQueue.Batch {
        final int serial;
        TestBatch(int id,int ticks,int units) { super(ticks,units); serial=id; }
    }
    private static TestBatch copy(TestBatch job) {
        return job==null ? null : new TestBatch(job.serial,job.remaining,job.pending);
    }
    private static void boundaries() {
        var q=new ForgeQueue<TestBatch>();
        var a=new TestBatch(1,2,7);
        var b=new TestBatch(2,1,1);
        check(q.offer(a,true));
        check(!q.offer(b,true) && q.current()==a && q.staged()==null);
        check(q.offer(b,false) && !q.accepts(false));
        check(!q.offer(new TestBatch(3,1,1),false));
        check(!q.advance(false,job -> {throw new AssertionError("unpowered");}) && a.remaining==2);
        check(q.advance(true,job -> {throw new AssertionError("early");}) && a.remaining==1);
        check(q.advance(true,job -> 0) && a.remaining==0 && a.pending==7);
        check(!q.advance(true,job -> 0) && a.remaining==0 && a.pending==7);
        check(!q.advance(false,job -> 7) && a.pending==7);
        check(q.advance(true,job -> {
            check(!q.accepts(false));
            check(!q.advance(true,nested -> 7));
            return 3;
        }));
        check(a.pending==4 && b.remaining==1 && !q.accepts(false));
        q.restore(copy(a),copy(b));
        check(q.current().serial==1 && q.staged().serial==2 && !q.accepts(true));
        check(q.advance(true,job -> job.pending));
        check(q.current().serial==2 && q.current().remaining==1 && !q.accepts(true));
        check(q.advance(true,job -> job.pending));
        check(q.current()==null && q.staged()==null);
        check(q.offer(new TestBatch(4,1,64),false));
        check(q.advance(true,job -> 16) && q.current().pending==48);
        check(!q.offer(new TestBatch(5,1,5),false));
        check(q.advance(true,job -> 48) && q.accepts(true));
    }
    /** Independent FIFO ledger with partial grid accepts, full returns, restarts and mode toggles. */
    private static void model(long seed) {
        var rng=new SplittableRandom(seed);
        var q=new ForgeQueue<TestBatch>();
        var ledger=new ArrayDeque<Integer>();
        long paid=0, delivered=0;
        int buffer=0, next=1;
        boolean blocking=false;
        for(int tick=0;tick<20000;tick++) {
            if(rng.nextInt(9)==0) blocking=!blocking;
            if(rng.nextInt(17)==0) {
                var old=q; q=new ForgeQueue<>();
                q.restore(copy(old.current()),copy(old.staged()));
            }
            boolean online=rng.nextInt(4)>0;
            boolean correctCore=rng.nextInt(7)>0;
            if(online && correctCore && rng.nextBoolean()) {
                int units=rng.nextInt(1,65);
                var candidate=new TestBatch(next,rng.nextInt(1,12),units);
                boolean expected=ledger.isEmpty() || (ledger.size()==1 && !blocking && q.current().remaining>0);
                boolean accepted=q.offer(candidate,blocking);
                check(accepted==expected);
                if(accepted) { ledger.add(next++); paid+=units; }
            }
            if(online && rng.nextInt(5)==0) {
                int drain=Math.min(buffer,rng.nextInt(74));
                delivered+=drain; buffer-=drain;
            }
            int before=q.current()==null ? 0 : q.current().remaining;
            int space=9*64-buffer;
            int[] moved={0};
            boolean advancing=online && correctCore;
            boolean changed=q.advance(advancing,j -> {
                check(advancing && j.remaining==0 && j.serial==ledger.getFirst());
                moved[0]=Math.min(space,Math.min(j.pending,rng.nextInt(65)));
                if(moved[0]==j.pending) ledger.removeFirst();
                return moved[0];
            });
            buffer+=moved[0];
            check(changed==(advancing && (before>0 || moved[0]>0)));
            check(buffer>=0 && buffer<=9*64);
            check(ledger.size()==(q.current()==null?0:1)+(q.staged()==null?0:1));
            check(Objects.equals(ledger.peek(),q.current()==null?null:q.current().serial));
            check(paid==delivered+buffer+(q.current()==null?0:q.current().pending)+(q.staged()==null?0:q.staged().pending));
        }
        while(q.current()!=null) {
            delivered+=buffer;
            buffer=0;
            int[] moved={0};
            q.advance(true,j->{check(j.serial==ledger.removeFirst());return moved[0]=j.pending;});
            buffer+=moved[0];
        }
        check(ledger.isEmpty() && paid==delivered+buffer);
    }
    private static void linkage() throws ReflectiveOperationException {
        // Load the compiled host against the pack's installed AE2 ABI without class initialization.
        var loader=ProviderCheck.class.getClassLoader();
        var port=Class.forName("com.iafenvoy.iceandfire.compat.dragonlink.PortEntity",false,loader);
        check(PatternProviderLogicHost.class.isAssignableFrom(port));
        check(port.getMethod("getLogic").getReturnType()==PatternProviderLogic.class);
        check(port.getDeclaredMethod("coreTarget",Direction.class).getReturnType()==ICraftingMachine.class);
        check(PatternProviderLogic.class.isAssignableFrom(Class.forName(port.getName()+"$ForgeLogic",false,loader)));
        check(ICraftingMachine.class.isAssignableFrom(Class.forName(port.getName()+"$CoreTarget",false,loader)));
        check(port.getMethod("openMenu",net.minecraft.world.entity.player.Player.class,appeng.menu.locator.MenuHostLocator.class)
                  .getDeclaringClass()==PatternProviderLogicHost.class);
    }
    public static void main(String[] args) throws Exception {
        linkage();
        boundaries();
        for(int seed=0;seed<24;++seed) model(20261221L+seed);
        System.out.println("ProviderCheck: "+tests+" assertions, 480000 simulated ticks, native host linkage, blocking, FIFO, partial return and resume OK");
    }
}
