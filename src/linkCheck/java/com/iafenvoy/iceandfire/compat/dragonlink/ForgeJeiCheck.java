package com.iafenvoy.iceandfire.compat.dragonlink;

import com.google.gson.*;
import net.minecraft.world.item.crafting.Ingredient;
import com.iafenvoy.iceandfire.recipe.DragonForgeRecipe;
import com.iafenvoy.iceandfire.api.DragonDefinition;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import mezz.jei.api.gui.builder.*;
import mezz.jei.api.gui.drawable.*;
import mezz.jei.api.gui.ingredient.*;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.transfer.*;
import mezz.jei.api.registration.*;
import com.iafenvoy.iceandfire.compat.jei.DragonForgeRecipeCategory;
import appeng.api.stacks.*;
import appeng.menu.me.items.PatternEncodingTermMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.ItemLike;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredBlock;
import tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverters;
import tamaized.ae2jeiintegration.integration.modules.jei.converters.ItemIngredientConverter;
import mezz.jei.api.helpers.IGuiHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.*;

/** Capture the real category callbacks, using JEI builder doubles without opening a client. */
public final class ForgeJeiCheck {
    private static int checks;
    private static void check(boolean v, Object msg) {
        ++checks;
        if (!v) throw new AssertionError(msg);
    }
    private static <T> T fake(Class<T> iface, InvocationHandler f) {
        return iface.cast(Proxy.newProxyInstance(ForgeJeiCheck.class.getClassLoader(), new Class<?>[]{iface}, f));
    }

    private final List<String> draws = new ArrayList<>();
    private final Map<IDrawableStatic,String> textures = new IdentityHashMap<>();
    private final List<Slot> ingredients = new ArrayList<>();


    private <T extends IDrawable> T drawable(Class<T> iface, String name) {
        return fake(iface, (p,m,a) -> {
            if (m.getName().equals("getHeight") || m.getName().equals("getWidth")) return 16;
            if (m.getName().equals("draw")) {
                draws.add(name+(a.length==1 ? "@0,0" : "@"+a[1]+","+a[2]));
                return null;
            }
            throw new AssertionError(m);
        });
    }
    private IGuiHelper gui() {
        return fake(IGuiHelper.class, (p,m,a) -> switch (m.getName()) {
            case "getSlotDrawable" -> drawable(IDrawableStatic.class, "empty");
            case "drawableBuilder" -> {
                String texture = a[0].toString();
                check(texture.startsWith("iceandfire:textures/gui/dragonforge_"), texture);
                boolean panel = (int)a[1] == 3;
                check(Arrays.equals(Arrays.copyOfRange(a,1,5),
                        panel ? new Object[]{3,4,170,79} : new Object[]{0,166,126,38}), Arrays.toString(a));
                String name = texture + (panel ? ":panel" : ":stream");
                yield fake(IDrawableBuilder.class, (self,method,args) -> switch (method.getName()) {
                    case "setTextureSize" -> {
                        check((int)args[0] == 256 && (int)args[1] == 256, name);
                        yield self;
                    }
                    case "build" -> {
                        var d = drawable(IDrawableStatic.class, name);
                        textures.put(d, name);
                        yield d;
                    }
                    default -> throw new AssertionError(method);
                });
            }
            case "createAnimatedDrawable" -> {
                check((int)a[1]==50 && a[2]==IDrawableAnimated.StartDirection.LEFT && !(boolean)a[3], "wipe");
                yield drawable(IDrawableAnimated.class, textures.get(a[0]));
            }
            default -> throw new AssertionError(m);
        });
    }

    private static ITypedIngredient<?> typed(ItemStack stack) {
        return fake(ITypedIngredient.class,(p,m,a) -> switch (m.getName()) {
            case "getType" -> VanillaTypes.ITEM_STACK;
            case "getIngredient" -> a==null?stack:Optional.of(stack);
            case "getItemStack" -> Optional.of(stack);
            default -> throw new AssertionError(m);
        });
    }

    private static final class Slot {
        final int x,y;
        final RecipeIngredientRole role;
        Object value;
        boolean frame;
        Slot(RecipeIngredientRole role,int x,int y){ this.role=role; this.x=x; this.y=y; }
        IRecipeSlotBuilder builder() {
            return fake(IRecipeSlotBuilder.class,(p,m,a) -> {
                switch (m.getName()) {
                    case "setStandardSlotBackground" -> frame=true;
                    case "addIngredients","addItemStack" -> value=a[0];
                    default -> throw new AssertionError(m);
                }
                return p;
            });
        }
        IRecipeSlotView view() {
            ItemStack[] data=value instanceof Ingredient ing ? ing.getItems() : new ItemStack[]{(ItemStack)value};
            var all=Arrays.stream(data).map(ForgeJeiCheck::typed).toList();
            return fake(IRecipeSlotView.class,(p,m,a) -> switch(m.getName()) {
                case "getRole" -> role;
                case "getAllIngredients" -> all.stream();
                case "getAllIngredientsList" -> all;
                case "getDisplayedIngredient" -> Optional.of(all.getFirst());
                case "getDisplayedItemStack" -> Optional.of(data[0]);
                default -> throw new AssertionError(m);
            });
        }
    }
    private IRecipeLayoutBuilder layout() {
        return fake(IRecipeLayoutBuilder.class,(p,m,a) -> {
            check(m.getName().equals("addSlot") && a.length==3,"non-native, invisible or widget slot: "+m);
            var s=new Slot((RecipeIngredientRole)a[0],(int)a[1],(int)a[2]);
            ingredients.add(s);
            return s.builder();
        });
    }
    private static ITooltipBuilder tip(List<String> lines) {
        return fake(ITooltipBuilder.class, (p,m,a) -> {
            switch (m.getName()) {
                case "add" -> {
                    var c = (Component)a[0];
                    lines.add(c.getContents() instanceof TranslatableContents tr ? tr.getKey() : c.getString());
                }
                case "clear" -> lines.clear();
                default -> throw new AssertionError(m);
            }
            return null;
        });
    }

    private static RecipeType<DragonForgeRecipe> page(String species) {
        return new RecipeType<>(ForgeJei.categoryId(species),DragonForgeRecipe.class);
    }
    private DragonForgeRecipeCategory category(String species) {
        var key=BreathKey.of(species);
        return new DragonForgeRecipeCategory(gui(),page(species),key.dragon.id(),
                drawable(IDrawableStatic.class,"icon"),Component.literal(species)) {};
    }

    private IRecipeSlotsView drawNative(DragonForgeRecipeCategory nativePage, DragonForgeRecipe recipe) {
        draws.clear();
        ingredients.clear();
        check(nativePage.getWidth()==170 && nativePage.getHeight()==79,"dimensions");
        nativePage.setRecipe(layout(), recipe, null);
        IRecipeSlotsView view=()->ingredients.stream().map(Slot::view).toList();
        nativePage.draw(recipe,view,null,0,0);
        var base=BreathKey.of(recipe.getDragonType()).dragon.id();
        String source="iceandfire:textures/gui/dragonforge_"+base+".png";
        check(draws.equals(List.of(source+":panel@0,0",source+":stream@9,19")),draws);
        check(ingredients.size()==3,"exactly 2 native inputs + 1 output");
        for(int i=0;i<2;i++) {
            var s=ingredients.get(i);
            check(s.role==RecipeIngredientRole.INPUT && s.frame && s.value==(i==0?recipe.getInput():recipe.getBlood()),"native ingredient");
            check(s.x==65+18*i && s.y==30,"native input position");
            for(int x=s.x-1;x<s.x+17;x++)for(int y=s.y-1;y<s.y+17;y++)
                check(ForgeDiagram.hit(x+.5,y+.5)==ForgeDiagram.Part.NONE,"native slot overlapped");
        }
        var out=ingredients.getLast();
        check(out.x==145 && out.y==31 && out.role==RecipeIngredientRole.OUTPUT && !out.frame
                && out.value==recipe.getResultItem(),"native output");
        return view;
    }

    private void exercise(DragonForgeRecipeCategory nativePage, DragonDefinition d, int amount, String duration) {
        var r=new DragonForgeRecipe(Ingredient.of(Items.IRON_INGOT,Items.GOLD_INGOT),
                Ingredient.of(Items.GLASS_BOTTLE),new ItemStack(Items.GOLD_INGOT,2),d.id(),amount);
        var view=drawNative(nativePage,r);
        var lines=new ArrayList<String>();
        var tooltip=tip(lines);
        ForgeJei.TIPS.decorateTooltips(tooltip,r,nativePage,view,26,34);
        check(lines.equals(List.of("jei.iceandfire.species."+d.id())),lines);
        for (int[] xy : new int[][]{{36,37},{50,37},{62,30},{79,24},{75,49},{103,39}}) {
            lines.clear();
            ForgeJei.TIPS.decorateTooltips(tooltip,r,nativePage,view,xy[0]+.8,xy[1]+.1);
            check(lines.equals(List.of(amount+" mB")),lines);
        }
        lines.clear();
        ForgeJei.TIPS.decorateTooltips(tooltip,r,nativePage,view,122,38);
        check(lines.equals(List.of(duration)),lines);
        for(int[] xy : new int[][]{{65,30},{83,30},{98,45},{145,31},{2,2},{9,19},{166,77}}) {
            lines.clear();
            ForgeJei.TIPS.decorateTooltips(tooltip,r,nativePage,view,xy[0],xy[1]);
            check(lines.isEmpty(),"wrong tooltip");
        }
        var plan=ForgePatternTransfer.plan(r,view);
        check(plan!=null && plan.inputs().size()==3 && plan.outputs().size()==1,"three processing groups");
        check(plan.inputs().getFirst().size()==2,"lost ingredient choice");
        check(plan.inputs().get(2).equals(List.of(new GenericStack(BreathKey.of(d.id()),amount))),"ME dragon breath");
        check(plan.outputs().getFirst().amount()==2,"preserve stack size");
        check(ForgePatternTransfer.plan(r,()->view.getSlotViews().subList(0,2))==null,"missing product");
        check(ForgePatternTransfer.plan(r,()->view.getSlotViews().subList(1,3))==null,"missing material");
        check(view.getSlotViews().size()==3,"side effect on JEI");
        var b=new BreathEncoding();
        var stack=plan.inputs().getLast().getFirst();
        check(b.getStackFromIngredient(b.getIngredientFromStack(stack)).equals(stack),"AE key converter");
    }

    static ForgePatternTransfer.Plan fromNative(DragonForgeRecipe recipe) {
        var h=new ForgeJeiCheck();
        var view=h.drawNative(h.category(recipe.getDragonType()),recipe);
        return ForgePatternTransfer.plan(recipe,view);
    }
    @SuppressWarnings({"unchecked","rawtypes","removal"})
    private static void registrations(List<DragonDefinition> defs) {
        var categories=new LinkedHashMap<ResourceLocation,RecipeType<DragonForgeRecipe>>();
        var icons=new LinkedHashMap<RecipeType<?>,ItemLike>();
        var tips=new HashSet<RecipeType<?>>();
        var transfers=new LinkedHashMap<RecipeType<?>,IRecipeTransferHandler>();
        var blocks=List.of(Blocks.GOLD_BLOCK,Blocks.ICE,Blocks.IRON_BLOCK,Blocks.DIAMOND_BLOCK);
        int index=0;
        for(var d:defs) {
            String uid="iceandfire:dragonforge_"+d.id();
            var type=page(d.id());
            check(type.getUid().toString().equals(uid),uid);
            categories.put(type.getUid(),type);
            DragonAe.CORES.put(d.id(), DeferredBlock.createBlock(BuiltInRegistries.BLOCK.getKey(blocks.get(index++))));
        }
        var helpers=fake(IJeiHelpers.class,(p,m,a) -> {
            check(m.getName().equals("getRecipeType") && a.length==2 && a[1]==DragonForgeRecipe.class,m);
            return Optional.ofNullable(categories.get(a[0]));
        });
        var catalyst=fake(IRecipeCatalystRegistration.class,(p,m,a)->{
            if(m.getName().equals("getJeiHelpers"))return helpers;
            check(m.getName().equals("addRecipeCatalysts"),m);
            var added=(ItemLike[])a[1];
            check(added.length==1 && icons.put((RecipeType<?>)a[0],added[0])==null,"duplicate catalyst");
            return null;
        });
        var plugin=new ForgeJei();
        plugin.registerCategories(fake(IRecipeCategoryRegistration.class,(p,m,a)->{throw new AssertionError("additional tab");}));
        plugin.registerRecipes(fake(IRecipeRegistration.class,(p,m,a)->{throw new AssertionError("duplicate recipe");}));
        plugin.registerRecipeCatalysts(catalyst);
        ForgeJei.addCore(catalyst,"absent",Blocks.AIR);
        plugin.registerAdvanced(fake(IAdvancedRegistration.class,(p,m,a)->{
            if(m.getName().equals("getJeiHelpers"))return helpers;
            check(m.getName().equals("addRecipeCategoryDecorator") && a[1]==ForgeJei.TIPS && tips.add((RecipeType<?>)a[0]),m);
            return null;
        }));
        var err=fake(IRecipeTransferError.class,(p,m,a)->{throw new AssertionError(m);});
        var handlerHelper=fake(IRecipeTransferHandlerHelper.class,(p,m,a)->{
            check(m.getName().equals("createInternalError"),m);return err;
        });
        var tr=fake(IRecipeTransferRegistration.class,(p,m,a)->switch(m.getName()) {
            case "getJeiHelpers" -> helpers;
            case "getTransferHelper" -> handlerHelper;
            case "addRecipeTransferHandler" -> {
                var handler=(IRecipeTransferHandler)a[0];
                check(handler.getRecipeType()==a[1] && transfers.put((RecipeType<?>)a[1],handler)==null,m);
                yield null;
            }
            default -> throw new AssertionError(m);
        });
        int[] preview={0};
        IUniversalRecipeTransferHandler<PatternEncodingTermMenu> normal=fake(IUniversalRecipeTransferHandler.class,(p,m,a)->switch(m.getName()) {
            case "getContainerClass" -> PatternEncodingTermMenu.class;
            case "getMenuType" -> Optional.empty();
            case "transferRecipe" -> { check(!(boolean)a[5],"preview attempted native write"); preview[0]++; yield null; }
            default -> throw new AssertionError(m);
        });
        ForgePatternTransfer.registerFor(tr,normal,(m,i,o)->{throw new AssertionError("hover wrote a pattern");});
        check(icons.size()==4 && tips.size()==4 && transfers.size()==4,"missing pages");
        for(var d:defs) {
            var key=page(d.id());
            check(icons.get(key)==DragonAe.CORES.get(d.id()).get() && tips.contains(key),"wrong ME catalyst");
            var handler=transfers.get(key);
            check(handler.getContainerClass()==PatternEncodingTermMenu.class,"wrong menu");
            var r=new DragonForgeRecipe(Ingredient.of(Items.IRON_INGOT),Ingredient.of(Items.GLASS_BOTTLE),
                    new ItemStack(Items.DIAMOND),d.id(),750);
            check(handler.transferRecipe(null,r,null,null,true,false)==null,"simulation failed");
            if(!d.id().equals("ice")) check(transfers.get(page("ice")).transferRecipe(null,r,null,null,false,true)==err,"wrong species");
        }
        check(preview[0]==4,"native preview delegate");
        DragonAe.CORES.clear();
    }
    /** Both the unlit and fully lit pictures must be reachable without touching an item slot. */
    private static void artworkCoverage(String base) throws Exception {
        String file = "/assets/iceandfire/textures/gui/dragonforge_"+base+".png";
        try (var in=DragonDefinition.class.getResourceAsStream(file)) {
            check(in!=null, file);
            var png=javax.imageio.ImageIO.read(in);
            check(png.getWidth()==256 && png.getHeight()==256, file);
            for (int y=19;y<57;++y) for (int x=9;x<135;++x) {
                if (x>=64 && x<100 && y>=29 && y<47) continue;
                if (png.getRGB(x+3,y+4)==0xffc6c6c6 && png.getRGB(x-9,166+y-19)==0xffc6c6c6) continue;
                var part=ForgeDiagram.hit(x+.5,y+.5);
                check(part!=ForgeDiagram.Part.NONE, base+" missing point "+x+","+y);
                if (x>=110) check(part==ForgeDiagram.Part.ARROW,"arrow");
                else if (x>=44) check(part==ForgeDiagram.Part.BREATH,"breath");
                else if (x<=34) check(part==ForgeDiagram.Part.HEAD,"head");
            }
        }
    }

    public static void main(String[] args) throws Exception {
        net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var defs=new ArrayList<DragonDefinition>();
        for (var base : DragonDefinition.BASES) {
            artworkCoverage(base);
            var json=JsonParser.parseString(Files.readString(Path.of(args[0],base+".json"))).getAsJsonObject();
            defs.add(DragonDefinition.parse(base,json));
        }
        defs.add(new DragonDefinition.Builder("tempest").base("lightning").name("Tempest").zhName("风暴")
                .tint("#89DDFC").piscivore(false).variant("storm_cloud","electric","aqua").build());
        for(var d:defs) BreathKey.register(d);
        IngredientConverters.register(new ItemIngredientConverter());
        BreathEncoding.register();
        SharedForgeCheck.run(defs);
        registrations(defs);
        var harness=new ForgeJeiCheck();
        var langs=DefaultCheck.files(defs,true,new LinkFeatures(true,true,true,true));
        var zh=JsonParser.parseString(new String(langs.get("iceandfire:lang/zh_cn.json"),
                java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        for(var d:defs) {
            check(zh.get("jei.iceandfire.species."+d.id()).getAsString().equals(d.zhName()+"龙"),"name");
            var category=harness.category(d.id());
            harness.exercise(category,d,1,"0.05 s");
            harness.exercise(category,d,750,"37.5 s");
            harness.exercise(category,d,1000,"50 s");
            harness.exercise(category,d,2000,"100 s");
            harness.exercise(category,d,Integer.MAX_VALUE,"107374182.35 s");
        }
        var rows=new ArrayList<String>();
        for(int y=0;y<79;y++){
            var row=new StringBuilder();
            for(int x=0;x<170;x++) row.append(switch(ForgeDiagram.hit(x+.5,y+.5)){
                case HEAD -> 'H'; case BREATH -> 'B'; case ARROW -> 'A'; case NONE -> '.';
            });
            rows.add(row.toString());
        }
        Path capture=Path.of(args[1]).getParent().resolve("review-jei-hotspots.txt");
        Files.write(capture,rows);
        System.out.println("ForgeJeiCheck: "+checks+" assertions, three original bases, custom Tempest, native category, 2+1 visible slots, 3 AE input groups, catalyst mapping, five cookTime values, preview-only and tooltips OK");
    }
}
