package com.iafenvoy.iceandfire.screen.gui.bestiary;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.BestiaryPage;
import com.iafenvoy.iceandfire.item.component.BestiaryPageComponent;
import com.iafenvoy.iceandfire.registry.*;
import com.iafenvoy.iceandfire.screen.menu.BestiaryMenu;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;

public class BestiaryScreen extends AbstractContainerScreen<BestiaryMenu> {
    protected static final int X = 390;
    protected static final int Y = 245;
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/gui/bestiary/bestiary.png");
    private static final ResourceLocation DRAWINGS_0 = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/gui/bestiary/drawings_0.png");
    private static final ResourceLocation DRAWINGS_1 = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/gui/bestiary/drawings_1.png");
    private static volatile int resourceGeneration;
    private int cachedGeneration = -1;
    private final Map<ResourceLocation, ParsedPage> pageCache = new HashMap<>();

    private record ParsedPage(List<Consumer<GuiGraphics>> drawings, List<String> text) { }

    public static void invalidatePageCache() {
        resourceGeneration++;
    }

    private ParsedPage currentPage() {
        if (this.cachedGeneration != resourceGeneration) {
            this.pageCache.clear();
            this.cachedGeneration = resourceGeneration;
        }
        String fileName = this.pageType.name() + "_" + this.bookPages + ".txt";
        String language = Minecraft.getInstance().options.languageCode.toLowerCase(Locale.ROOT);
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "lang/bestiary/" + language + "_0/" + fileName);
        return this.pageCache.computeIfAbsent(location, key -> this.loadPage(key, fileName));
    }

    private ParsedPage loadPage(ResourceLocation location, String fileName) {
        var manager = Minecraft.getInstance().getResourceManager();
        Optional<Resource> resource = manager.getResource(location);
        if (resource.isEmpty()) resource = manager.getResource(ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "lang/bestiary/en_us_0/" + fileName));
        List<Consumer<GuiGraphics>> drawings = new ArrayList<>();
        List<String> text = new ArrayList<>();
        if (resource.isEmpty()) {
            IceAndFire.LOGGER.warn("Missing bestiary page {}", location);
            return new ParsedPage(List.of(), List.of());
        }
        try (var reader = resource.get().openAsReader()) {
            int blockDepth = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.contains("<") && !line.contains(">")) {
                    text.add(line);
                    continue;
                }
                try {
                    if (line.startsWith("<image>")) {
                        String[] fields = line.substring(8, line.length() - 1).trim().split("\\s+");
                        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/gui/bestiary/" + fields[0]);
                        int x = Integer.parseInt(fields[1]), y = Integer.parseInt(fields[2]);
                        int u = Integer.parseInt(fields[3]), v = Integer.parseInt(fields[4]);
                        int width = Integer.parseInt(fields[5]), height = Integer.parseInt(fields[6]);
                        float scale = Float.parseFloat(fields[7]) * 512F;
                        drawings.add(ms -> this.drawImage(ms, texture, x, y, u, v, width, height, scale));
                    } else if (line.startsWith("<item>") || line.startsWith("<block>")) {
                        boolean block = line.startsWith("<block>");
                        String[] fields = line.substring(block ? 8 : 7, line.length() - 1).trim().split("\\s+");
                        ItemStack stack = new ItemStack(getItemByRegistryName(fields[0]));
                        int x = Integer.parseInt(fields[2]), y = Integer.parseInt(fields[3]);
                        float scale = Float.parseFloat(fields[4]) * 2F;
                        int depth = block ? ++blockDepth : 0;
                        drawings.add(ms -> {
                            RenderSystem.enableDepthTest();
                            if (block) this.drawBlockStack(ms, stack, x, y, scale, depth);
                            else this.drawItemStack(ms, stack, x, y, scale);
                        });
                    } else if (line.startsWith("<recipe>")) {
                        String[] fields = line.substring(9, line.length() - 1).trim().split("\\s+");
                        float scale = Float.parseFloat(fields[fields.length - 1]);
                        int x = Integer.parseInt(fields[fields.length - 3]), y = Integer.parseInt(fields[fields.length - 2]);
                        ItemStack result = new ItemStack(getItemByRegistryName(fields[0]));
                        ItemStack[] ingredients = new ItemStack[9];
                        Arrays.fill(ingredients, ItemStack.EMPTY);
                        int slot = 8;
                        for (int i = fields.length - 5; i >= 2; i -= 2)
                            ingredients[slot--] = new ItemStack(getItemByRegistryName(fields[i]));
                        drawings.add(ms -> { RenderSystem.enableDepthTest(); this.drawRecipe(ms, result, ingredients, x, y, scale); });
                    }
                } catch (RuntimeException exception) {
                    IceAndFire.LOGGER.warn("Invalid bestiary directive in {}: {}", location, line, exception);
                }
            }
        } catch (IOException exception) {
            IceAndFire.LOGGER.error("Could not read bestiary page {}", location, exception);
        }
        return new ParsedPage(List.copyOf(drawings), List.copyOf(text));
    }
    public final List<BestiaryPage> allPageTypes = new ArrayList<>();
    public final List<IndexPageButton> indexButtons = new ArrayList<>();
    protected final ItemStack book;
    public BestiaryPage pageType;
    public ChangePageButton previousPage;
    public ChangePageButton nextPage;
    public int bookPages;
    public int indexPages;
    public int indexPagesTotal = 1;
    protected boolean index;

    public BestiaryScreen(BestiaryMenu container, Inventory inv, Component name) {
        super(container, inv, name);
        this.book = container.getBook();
        if (!this.book.isEmpty() && this.book.getItem() == IafItems.BESTIARY.get())
            if (this.book.has(IafDataComponents.BESTIARY_PAGES.get())) {
                BestiaryPageComponent component = this.book.get(IafDataComponents.BESTIARY_PAGES.get());
                if (component == null) component = new BestiaryPageComponent(List.of());
                this.allPageTypes.addAll(component.pages());
                // Make sure the pageCount are sorted according to the enum
                this.allPageTypes.sort(Comparator.comparingInt(IafRegistries.BESTIARY_PAGE::getId));
                this.indexPagesTotal = (int) Math.ceil(component.pages().size() / 10D);
            }
        this.index = true;
    }

    private static Item getItemByRegistryName(String registryName) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(registryName));
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();
        this.indexButtons.clear();
        int centerX = (this.width - X) / 2;
        int centerY = (this.height - Y) / 2;
        this.previousPage = new ChangePageButton(centerX + 15, centerY + 215, false, 0, (p_214132_1_) -> {
            if ((this.index ? this.indexPages > 0 : this.pageType != null)) {
                if (this.index) {
                    this.indexPages--;
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(IafSounds.BESTIARY_PAGE.get(), 1.0F));
                } else if (this.bookPages > 0) {
                    this.bookPages--;
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(IafSounds.BESTIARY_PAGE.get(), 1.0F));
                } else this.index = true;
            }
        });
        this.addRenderableWidget(this.previousPage);
        this.nextPage = new ChangePageButton(centerX + 357, centerY + 215, true, 0, (p_214132_1_) -> {
            if (this.index ? this.indexPages < this.indexPagesTotal - 1 : this.pageType != null && this.bookPages < this.pageType.pageCount()) {
                if (this.index) this.indexPages++;
                else this.bookPages++;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(IafSounds.BESTIARY_PAGE.get(), 1.0F));
            }
        });
        this.addRenderableWidget(this.nextPage);
        if (!this.allPageTypes.isEmpty()) {
            for (int i = 0; i < this.allPageTypes.size(); i++) {
                //noinspection ExtractMethodRecommender
                int xIndex = i % -2;
                int yIndex = i % 10;
                int id = 2 + i;
                IndexPageButton button = new IndexPageButton(centerX + 15 + (xIndex * 200), centerY + 10 + (yIndex * 20) - (xIndex == 1 ? 20 : 0), Component.translatable("bestiary." + this.allPageTypes.get(i).name().toLowerCase(Locale.ROOT)), widget -> {
                    if (this.indexButtons.get(id - 2) != null && this.allPageTypes.get(id - 2) != null) {
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(IafSounds.BESTIARY_PAGE.get(), 1.0F));
                        this.index = false;
                        this.bookPages = 0;
                        this.pageType = this.allPageTypes.get(id - 2);
                    }
                });
                this.indexButtons.add(button);
                this.addRenderableWidget(button);
            }
        }
    }

    @Override
    public void render(@NotNull GuiGraphics context, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(context, mouseX, mouseY, partialTicks);
        for (Renderable widget : this.renderables)
            if (widget instanceof IndexPageButton button) {
                button.active = this.index;
                button.visible = this.index;
            }
        for (int i = 0; i < this.indexButtons.size(); i++)
            this.indexButtons.get(i).active = i < 10 * (this.indexPages + 1) && i >= 10 * (this.indexPages) && this.index;
        RenderSystem.setShaderColor(1, 1, 1, 1);
        super.render(context, mouseX, mouseY, partialTicks);
        int cornerX = (this.width - X) / 2;
        int cornerY = (this.height - Y) / 2;
        context.pose().pushPose();
        context.pose().translate(cornerX, cornerY, 0.0F);
        RenderSystem.disableDepthTest();
        if (!this.index) {
            this.drawPerPage(context, this.bookPages);
            int pageLeft = this.bookPages * 2 + 1;
            int pageRight = pageLeft + 1;
            context.drawString(this.font, String.valueOf(pageLeft), X / 4, Y - 32, 0X303030, false);
            context.drawString(this.font, String.valueOf(pageRight), X * 3 / 4, Y - 32, 0X303030, false);
        }
        context.pose().popPose();
        this.renderables.forEach((widget -> widget.render(context, mouseX, mouseY, partialTicks)));
        RenderSystem.enableDepthTest();
    }

    @Override
    protected void renderBg(GuiGraphics context, float delta, int mouseX, int mouseY) {
        int cornerX = (this.width - X) / 2;
        int cornerY = (this.height - Y) / 2;
        context.blit(TEXTURE, cornerX, cornerY, 0, 0, X, Y, 390, 390);
    }

    public void drawPerPage(GuiGraphics ms, int bookPages) {
        this.imageFromTxt(ms);
        LocalPlayer player = Minecraft.getInstance().player;
        assert player != null;
        if (this.pageType.equals(IafBestiaryPages.INTRODUCTION)) {
            if (bookPages == 1) {
                this.drawItemStack(ms, new ItemStack(IafBlocks.SAPPHIRE_ORE.get()), 30, 20, 2.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.SAPPHIRE_GEM.get()), 40, 55, 2F);
                ms.pose().pushPose();
                ms.pose().scale(1.5F, 1.5F, 1F);
                this.drawImage(ms, DRAWINGS_0, 144, 0, 389, 1, 50, 50, 512F);
                ms.pose().popPose();
                boolean drawGold = player.tickCount % 20 < 10;
                this.drawItemStack(ms, new ItemStack(drawGold ? Items.GOLD_NUGGET : IafItems.SILVER_NUGGET.get()), 144, 34, 1.5F);
                this.drawItemStack(ms, new ItemStack(drawGold ? Items.GOLD_NUGGET : IafItems.SILVER_NUGGET.get()), 161, 34, 1.5F);
                this.drawItemStack(ms, new ItemStack(drawGold ? IafBlocks.GOLD_PILE.get() : IafBlocks.SILVER_PILE.get()), 151, 7, 2F);
                ms.pose().pushPose();
                ms.pose().scale(1.5F, 1.5F, 1F);
                this.drawImage(ms, DRAWINGS_0, 144, 90, 389, 1, 50, 50, 512F);
                ms.pose().popPose();
                this.drawItemStack(ms, new ItemStack(Blocks.OAK_PLANKS), 161, 124, 1.5F);
                this.drawItemStack(ms, new ItemStack(Blocks.OAK_PLANKS), 161, 107, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.MANUSCRIPT.get()), 161, 91, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafBlocks.LECTERN.get()), 151, 78, 2F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.TAMED_DRAGONS)) {
            if (bookPages == 0) {
                ms.pose().pushPose();
                ms.pose().scale(1.5F, 1.5F, 1F);
                this.drawImage(ms, DRAWINGS_0, 144, 90, 389, 1, 50, 50, 512F);
                ms.pose().popPose();
                this.drawItemStack(ms, new ItemStack(Items.BONE), 145, 124, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.PORKCHOP), 145, 107, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.BONE), 145, 91, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.PORKCHOP), 161, 124, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.BONE), 161, 107, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.PORKCHOP), 161, 91, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.BONE), 177, 124, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.PORKCHOP), 177, 107, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.BONE), 177, 91, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_MEAL.get()), 151, 78, 2F);
            }
            if (bookPages == 1) {
                ms.pose().pushPose();
                ms.pose().scale(1.5F, 1.5F, 1F);
                this.drawImage(ms, DRAWINGS_0, 144, 0, 389, 1, 50, 50, 512F);
                ms.pose().popPose();
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_SKULL_FIRE.get()), 161, 17, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.STICK), 161, 32, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_STAFF.get()), 151, 10, 2F);
            }
            if (bookPages == 2) {
                ms.pose().pushPose();
                this.drawItemStack(ms, new ItemStack(IafBlocks.FIRE_LILY.get()), 5, 14, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafBlocks.FROST_LILY.get()), 17, 14, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafBlocks.LIGHTNING_LILY.get()), 30, 14, 3.75F);
                ms.pose().popPose();
                ms.pose().pushPose();
                ms.pose().scale(1.5F, 1.5F, 1F);
                this.drawImage(ms, DRAWINGS_0, 144, 0, 389, 1, 50, 50, 512F);
                ms.pose().popPose();
                int type = (player.tickCount / 20) % 3;
                this.drawItemStack(ms, new ItemStack(type == 0 ? IafBlocks.FIRE_LILY.get() : type == 1 ? IafBlocks.FROST_LILY.get() : IafBlocks.LIGHTNING_LILY.get()), 161, 17, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.BOWL), 161, 32, 1.5F);
                this.drawItemStack(ms, new ItemStack(type == 0 ? Items.BLAZE_ROD : type == 1 ? Items.PRISMARINE_CRYSTALS : Items.CHORUS_FRUIT), 177, 17, 1.5F);
                this.drawItemStack(ms, new ItemStack(type == 0 ? IafItems.FIRE_STEW.get() : type == 1 ? IafItems.FROST_STEW.get() : IafItems.LIGHTNING_STEW.get()), 151, 10, 2F);

                ms.pose().pushPose();
                ms.pose().scale(1.5F, 1.5F, 1F);
                this.drawImage(ms, DRAWINGS_0, 144, 65, 389, 1, 50, 50, 512F);
                ms.pose().popPose();

                this.drawItemStack(ms, new ItemStack(Items.STICK), 144, 97, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 180, 110, 1.35f);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 180, 92, 1.35f);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 198, 92, 1.35f);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 198, 74, 1.35f);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_HORN.get()), 151, 60, 2F);

            }
            if (bookPages == 3) {
                int j = 18;
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONARMOR_IRON_HEAD.get(), 1), j += 16, 60, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONARMOR_IRON_NECK.get(), 1), j += 16, 60, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONARMOR_IRON_BODY.get(), 1), j += 16, 60, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONARMOR_IRON_TAIL.get(), 1), j + 16, 60, 1.5F);

                ms.pose().pushPose();
                ms.pose().scale(1.5F, 1.5F, 1F);
                this.drawImage(ms, DRAWINGS_0, 144, 10, 389, 1, 50, 50, 512F);
                ms.pose().popPose();
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 160, 12, 1.35f);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 180, 31, 1.35f);
                this.drawItemStack(ms, new ItemStack(Items.IRON_INGOT), 199, 50, 1.35f);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_FLUTE.get()), 151, 18, 2F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.MATERIALS)) {
            if (bookPages == 0) {
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONSCALES_RED.get()), 18, 14, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 70, 8, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafItems.WITHERBONE.get()), 112, 65, 2.5F);

                int j = 18;
                this.drawItemStack(ms, new ItemStack(IafDragonColors.RED.helmet.get()), j += 16, 110, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafDragonColors.RED.chestplate.get()), j += 16, 110, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafDragonColors.RED.leggings.get()), j += 16, 110, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafDragonColors.RED.boots.get()), j + 16, 110, 1.5F);
            }
            if (bookPages == 1) {
                int j = 1;
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONBONE_SWORD.get()), j += 16, 14, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONBONE_PICKAXE.get()), j += 16, 14, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONBONE_AXE.get()), j += 16, 14, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONBONE_SHOVEL.get()), j += 16, 14, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONBONE_HOE.get()), j += 16, 14, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BOW.get()), j + 16, 14, 1.5F);

                this.drawItemStack(ms, new ItemStack(IafItems.FIRE_DRAGON_FLESH.get()), 18, 24, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafItems.FIRE_DRAGON_HEART.get()), 70, 14, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_SKULL_FIRE.get()), 70, 39, 3.75F);
            }
            if (bookPages == 2)
                this.drawItemStack(ms, new ItemStack(IafItems.FIRE_DRAGON_BLOOD.get()), 18, 20, 3.75F);
        } else if (this.pageType.equals(IafBestiaryPages.ALCHEMY)) {
            if (bookPages == 0) {
                this.drawItemStack(ms, new ItemStack(IafItems.FIRE_DRAGON_BLOOD.get()), 2, 24, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafItems.ICE_DRAGON_BLOOD.get()), 18, 24, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafItems.LIGHTNING_DRAGON_BLOOD.get()), 34, 24, 3.75F);
                int type = (player.tickCount / 20) % 3;
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONBONE_SWORD.get()), 161, 17, 1.5F);
                this.drawItemStack(ms, new ItemStack(type == 0 ? IafItems.FIRE_DRAGON_BLOOD.get() : type == 1 ? IafItems.ICE_DRAGON_BLOOD.get() : IafItems.LIGHTNING_DRAGON_BLOOD.get()), 161, 32, 1.5F);
                this.drawItemStack(ms, new ItemStack(type == 0 ? IafItems.DRAGONBONE_SWORD_FIRE.get() : type == 1 ? IafItems.DRAGONBONE_SWORD_ICE.get() : IafItems.DRAGONBONE_SWORD_LIGHTNING.get()), 151, 10, 2F);
                ms.pose().pushPose();
                ms.pose().scale(1.5F, 1.5F, 1F);
                this.drawImage(ms, DRAWINGS_0, 144, 0, 389, 1, 50, 50, 512F);
                ms.pose().popPose();
            }
        }
        this.writeFromTxt(ms);
    }

    public void imageFromTxt(GuiGraphics ms) {
        for (var drawing : this.currentPage().drawings()) drawing.accept(ms);
    }

    private void drawRecipe(GuiGraphics ms, ItemStack result, ItemStack[] ingredients, int x, int y, float scale) {
        ms.pose().pushPose();
        ms.pose().translate(x, y, 0.0D);
        ms.pose().scale(scale, scale, scale);
        ms.pose().popPose();
        for (int i = 0; i < 9; i++) {
            ms.pose().pushPose();
            ms.pose().translate(44, 20, 32.0D);
            ms.pose().translate(x + i % 3 * 22 * scale, y + Math.floor((double) i / 3) * 22 * scale, 0.0D);
            ms.renderItem(ingredients[i], 0, 0);
            ms.pose().popPose();
        }
        ms.pose().pushPose();
        ms.pose().translate(40, 20, 32.0D);
        float finScale = scale * 1.5F;
        ms.pose().translate((x + 70.0F * finScale), (y + 10.0F * finScale), 0.0D);
        ms.pose().scale(finScale, finScale, finScale);
        ms.renderItem(result, 0, 0);
        ms.pose().popPose();

        ms.pose().pushPose();
        ms.pose().translate(x, y, 0);
        ms.pose().scale(scale, scale, 0);
        ms.pose().translate(37F, 13, 1F);
        ms.pose().scale(1.5F, 1.5F, 1F);
        this.drawImage(ms, DRAWINGS_0, 0, 0, 389, 1, 50, 50, 512F);
        ms.pose().popPose();
    }

    public void writeFromTxt(GuiGraphics ms) {
        int linenumber = 0;
        for (String line : this.currentPage().text()) {
            ms.pose().pushPose();
            if (this.usingVanillaFont()) {
                ms.pose().scale(0.945F, 0.945F, 0.945F);
                ms.pose().translate(0, 5.5F, 0);
            }
            if (linenumber <= 19)
                this.font.drawInBatch(line, 15, 20 + linenumber * 10, 0X303030, false, ms.pose().last().pose(), ms.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            else
                this.font.drawInBatch(line, 220, (linenumber - 19) * 10, 0X303030, false, ms.pose().last().pose(), ms.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            linenumber++;
            ms.pose().popPose();
        }
        ms.pose().pushPose();
        String s = I18n.get("bestiary." + this.pageType.name());
        float scale = this.font.width(s) <= 100 ? 2 : this.font.width(s) * 0.0125F;
        ms.pose().scale(scale, scale, scale);
        this.font.drawInBatch(s, 10, 2, 0x7a756a, false, ms.pose().last().pose(), ms.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        ms.pose().popPose();
    }

    private boolean usingVanillaFont() {
        return this.font == Minecraft.getInstance().font;
    }

    public void drawImage(GuiGraphics ms, ResourceLocation texture, int x, int y, int u, int v, int width, int height, float scale) {
        ms.pose().pushPose();
        RenderSystem.setShaderTexture(0, texture);
        ms.pose().scale(scale / 512F, scale / 512F, scale / 512F);
        ms.blit(texture, x, y, u, v, width, height, 512, 512);
        ms.pose().popPose();
    }

    private void drawItemStack(GuiGraphics ms, ItemStack stack, int x, int y, float scale) {
        ms.pose().pushPose();
        ms.pose().scale(scale, scale, scale);
        ms.renderItem(stack, x, y);
        ms.pose().popPose();
    }

    private void drawBlockStack(GuiGraphics ms, ItemStack stack, int x, int y, float scale, int zScale) {
        ms.pose().pushPose();
        ms.pose().scale(scale, scale, scale);
        ms.pose().translate(0, 0, zScale * 10);
        ms.renderItem(stack, x, y);
        ms.pose().popPose();
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics context, int mouseX, int mouseY) {
        //Remove texts.
    }
}
