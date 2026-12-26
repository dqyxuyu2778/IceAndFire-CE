package com.iafenvoy.iceandfire.compat.jei;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.gui.navigation.ScreenPosition;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;

/** One native JEI layout per species. The focus slot drives both previews, including bookmarked eggs. */
public final class HatchRecipes extends AbstractRecipeCategory<HatchRecipes.Row> {
    public static final RecipeType<Row> TYPE=RecipeType.create("iceandfire","egg_incubation",Row.class);
    public record Row(String name, List<ItemStack> eggs, Map<Item, DragonColor> variants) {}
    private final IDrawable arrow;
    public HatchRecipes(IGuiHelper helper) {
        super(TYPE,Component.translatable("jei.iceandfire.incubation"),
                helper.createDrawableItemLike(com.iafenvoy.iceandfire.registry.IafDragonColors.RED.getEggItem()),176,76);
        arrow=helper.createAnimatedRecipeArrow(40);
    }

    public static List<Row> rows() {
        List<Row> rows=new ArrayList<>();
        for (String name:List.of("fire","ice","lightning","abyss","stardust","radium")) {
            DragonType type=IafRegistries.DRAGON_TYPE.get(IceAndFire.id(name));
            if (type==null) continue;
            Map<Item,DragonColor> variants = new LinkedHashMap<>();
            for (DragonColor color : type.colors()) variants.put(color.getEggItem(),color);
            if (!variants.isEmpty()) rows.add(new Row(name,variants.keySet().stream().map(ItemStack::new).toList(),Map.copyOf(variants)));
        }
        return rows;
    }

    @Override public void setRecipe(IRecipeLayoutBuilder builder, Row row, IFocusGroup focus) {
        builder.addSlot(RecipeIngredientRole.INPUT,7,28).addItemStacks(row.eggs).setStandardSlotBackground();
    }

    // Let JEI discard the preview together with this recipe layout. A category-wide
    // scene cache would keep the previous ClientLevel alive across dimension changes.
    @Override public void createRecipeExtras(IRecipeExtrasBuilder extras, Row row, IFocusGroup focuses) {
        var slot = extras.getRecipeSlots().getSlots(RecipeIngredientRole.INPUT).getFirst();
        extras.addWidget(new IRecipeWidget() {
            private final ScreenPosition origin = new ScreenPosition(0, 0);
            private HatchScene scene;
            @Override public ScreenPosition getPosition() { return origin; }

            @Override public void drawWidget(GuiGraphics g, double mouseX, double mouseY) {
                var item = slot.getDisplayedItemStack().orElse(row.eggs.getFirst()).getItem();
                var color = row.variants.getOrDefault(item, row.variants.get(row.eggs.getFirst().getItem()));
                var level = Minecraft.getInstance().level;
                if (level != null && net.neoforged.fml.ModList.get().isLoaded("ponder")) {
                    if (scene == null || !scene.current(level)) scene = new HatchScene(level, row.name);
                    scene.draw(g, color, (int)(Util.getMillis() / 50L % 108000L));
                } else {
                    scene = null;
                    // Standalone installations may omit Ponder entirely.
                    g.renderItem(new ItemStack(item), 42, 28);
                    g.renderItem(new ItemStack(color.getType().getSkullItem()), 129, 28);
                }
            }
        });
    }

    @Override public void draw(Row row,IRecipeSlotsView view,GuiGraphics g,double mx,double my) {
        var font=Minecraft.getInstance().font;
        g.drawString(font,Component.translatable("jei.iceandfire.incubation."+row.name+".name"),4,3,0x393939,false);
        int t=IafCommonConfig.INSTANCE.dragon.eggBornTime.getValue();
        boolean ice=row.name.equals("ice"),minutes=t%1200==0;
        Component duration=Component.translatable("jei.iceandfire.incubation."+(ice?"ice_":"")+(minutes?"minutes":"seconds"),
                minutes ? t/1200 : (t+19)/20);
        int x=172-font.width(duration);
        g.drawString(font,duration,x,3,0x4f5056,false);
        g.pose().pushPose();
        g.pose().translate(x-12,2,0);
        g.pose().scale(.625f,.625f,1);
        g.renderItem(new ItemStack(Items.CLOCK),0,0);
        g.pose().popPose();
        arrow.draw(g,79,28);
        var info=Component.translatable("jei.iceandfire.incubation."+row.name+".rule");
        float scale=Math.min(1,170f/Math.max(1,font.width(info)));
        g.pose().pushPose(); g.pose().translate(88,63,0); g.pose().scale(scale,scale,1);
        g.drawString(font,info,-font.width(info)/2,0,0x383843,false);
        g.pose().popPose();
    }
}
