package com.iafenvoy.iceandfire.compat.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.ui.*;

/** Recipe work in ticks, not an ETA. A normal forge can accelerate or cool. */
public record ForgeGauge(String dragon, int done, int total, State status) {
    public static final String KEY = "iceandfire:forge_progress";
    public enum State { ACTIVE, COOLING, PAUSED, RETURN }
    public static ForgeGauge normal(String id, double points, int required, int fire, boolean formed, boolean matched) {
        if (!formed || !matched || required < 1 || !Double.isFinite(points) || points <= 0) return null;
        return new ForgeGauge(id, (int)Math.min(required,points), required, fire > 0 ? State.ACTIVE : State.COOLING);
    }
    public static ForgeGauge me(String id, int remaining, int ticks, boolean online, boolean formed) {
        if (!formed || ticks <= 0 || remaining < 0 || remaining > ticks) return null;
        return new ForgeGauge(id, ticks - remaining, ticks, remaining == 0 ? State.RETURN : online ? State.ACTIVE : State.PAUSED);
    }
    public float fraction() { return (float) done / total; }
    public int percent() { return (int) (100L * done / total); }
    public static String seconds(int points) {
        return Integer.toString(points / 20);
    }
    public ResourceLocation texture() { return ResourceLocation.fromNamespaceAndPath("iceandfire","block/"+dragon+"_dragon_breath"); }
    public Component label(){
        String p = percent()+"%";
        // Only show a full timer when the recipe has actually finished.
        String duration = Integer.toString(Math.ceilDiv(total, 20));
        String elapsed = done == total ? duration : seconds(done);
        String t = elapsed + " s / " + duration + " s";
        return switch (status) {
            case ACTIVE -> Component.translatable("jade.iceandfire.forge.active", t, p);
            case COOLING -> Component.translatable("jade.iceandfire.forge.cooling", t, p);
            case PAUSED -> Component.translatable("jade.iceandfire.forge.paused", t, p);
            case RETURN -> Component.translatable("jade.iceandfire.forge.return", p);
        };
    }
    public IElement element(IElementHelper helper, BoxStyle box, IElement fill){
        return helper.progress(fraction(), label(), helper.progressStyle().fitContentX(true).overlay(fill).textColor(0xffffffff),box,true);
    }
    public void send(CompoundTag data) {
        var row = new CompoundTag();
        save(row);
        data.put(KEY,row);
    }
    public void save(CompoundTag n){
        n.putString("dragon",dragon); n.putInt("done",done); n.putInt("total",total);n.putString("phase",status.name());
    }
    public static ForgeGauge read(CompoundTag n){
        String id = n.getString("dragon");
        int t = n.getInt("total"), d = n.getInt("done");
        if (!n.contains("done", net.minecraft.nbt.Tag.TAG_INT) || id.isEmpty() || id.length() > 256 || !ResourceLocation.isValidPath(id) || t<=0 || d<0 || d>t) return null;
        for (var phase:State.values()) if (phase.name().equals(n.getString("phase"))) return new ForgeGauge(id,d,t,phase);
        return null;
    }
}
