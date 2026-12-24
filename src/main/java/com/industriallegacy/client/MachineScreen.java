package com.industriallegacy.client;

import com.industriallegacy.blockentity.CannerBlockEntity;
import com.industriallegacy.blockentity.ElectricBlockEntity;
import com.industriallegacy.blockentity.ElectrolyzerBlockEntity;
import com.industriallegacy.blockentity.GeothermalGeneratorBlockEntity;
import com.industriallegacy.blockentity.InductionFurnaceBlockEntity;
import com.industriallegacy.blockentity.PumpBlockEntity;
import com.industriallegacy.blockentity.StandardMachineBlockEntity;
import com.industriallegacy.blockentity.StorageBlockEntity;
import com.industriallegacy.blockentity.TransformerBlockEntity;
import com.industriallegacy.compat.Ids;
import com.industriallegacy.energy.EnergyTier;
import com.industriallegacy.menu.MachineMenu;
import java.util.Locale;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
//? if <1.20 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
*///?} else if <26.1 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?}

/**
 * The screen for every energy block. Drawing goes through {@link #blit}, {@link #text} and
 * {@link #tooltip}, which hide the three rendering APIs the supported versions use.
 */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int LABEL = 0xFF404040;
    private static final int STORAGE_TEXT = 0xFF403230;
    private static final int VALUE = 0xFF20EB3E;
    private static final int BUTTON_TEXT = 0xFFE0E0E0;

    private final ResourceLocation texture;
    //? if <1.20 {
    /*private PoseStack g;
    *///?} else if <26.1 {
    private GuiGraphics g;
    //?} else {
    /*private GuiGraphicsExtractor g;
    *///?}

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        //? if <26.1 {
        super(menu, inventory, title);
        this.imageHeight = menu.kind.height;
        //?} else {
        /*super(menu, inventory, title, 176, menu.kind.height);
        *///?}
        this.inventoryLabelY = this.imageHeight - 94;
        this.texture = Ids.id("textures/gui/" + menu.kind.name().toLowerCase(Locale.ROOT) + ".png");
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
    }

    // ------------------------------------------------------------------ drawing primitives

    private void blit(int x, int y, int u, int v, int w, int h) {
        //? if <1.20 {
        /*RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, this.texture);
        this.blit(this.g, x, y, u, v, w, h);
        *///?} else if <1.21.11 {
        this.g.blit(this.texture, x, y, u, v, w, h);
        //?} else {
        /*this.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, this.texture, x, y, (float) u, (float) v, w, h, 256, 256);
        *///?}
    }

    private void text(Component text, int x, int y, int color) {
        //? if <1.20 {
        /*this.font.draw(this.g, text, x, y, color);
        *///?} else if <26.1 {
        this.g.drawString(this.font, text, x, y, color, false);
        //?} else {
        /*this.g.text(this.font, text, x, y, color, false);
        *///?}
    }

    private void tooltip(Component text, int mouseX, int mouseY) {
        //? if <1.20 {
        /*this.renderTooltip(this.g, text, mouseX, mouseY);
        *///?} else if <1.21.11 {
        this.g.renderTooltip(this.font, text, mouseX, mouseY);
        //?} else {
        /*this.g.setTooltipForNextFrame(this.font, text, mouseX, mouseY);
        *///?}
    }

    private boolean over(double mouseX, double mouseY, int x, int y, int w, int h) {
        double rx = mouseX - this.leftPos;
        double ry = mouseY - this.topPos;
        return rx >= x && rx < x + w && ry >= y && ry < y + h;
    }

    // ------------------------------------------------------------------ layout

    private void drawBackground() {
        int x = this.leftPos;
        int y = this.topPos;
        this.blit(x, y, 0, 0, this.imageWidth, this.imageHeight);
        switch (this.menu.kind) {
            case STORAGE -> {
                if (this.menu.machine instanceof StorageBlockEntity storage) {
                    this.blit(x + 79, y + 38, 176, 20, bar(this.menu.energy(), storage.capacity()), 9);
                }
                this.blit(x + 152, y + 4, 176, 0, 20, 20);
                this.blit(x + 154, y + 6, 16 * this.menu.get(2), 200, 16, 16);
            }
            case TRANSFORMER -> {
                for (int i = 0; i < 3; i++) {
                    this.blit(x + 7, y + 65 + 20 * i, 0, 219, 144, 20);
                }
                this.blit(x + 152, y + 67 + 20 * this.menu.get(0), 176, 0, 16, 16);
            }
            case GENERATOR -> {
                int fuel = this.menu.get(2);
                int total = this.menu.get(3);
                if (fuel > 0 && total > 0) {
                    int h = Math.max(1, Math.min(14, (int) Math.ceil(14.0 * fuel / total)));
                    this.blit(x + 57, y + 36 + 14 - h, 176, 14 - h, 14, h);
                }
                this.blit(x + 100, y + 39, 176, 20, bar(this.menu.energy(), 4000.0), 9);
            }
            case SOLAR -> {
                if (this.menu.get(0) == 1) {
                    this.blit(x + 81, y + 45, 176, 0, 14, 14);
                }
            }
            case GEOTHERMAL -> {
                int h = this.menu.get(2);
                this.blit(x + 66, y + 36 + 14 - h, 176, 14 - h, 14, h);
                this.blit(x + 89, y + 39, 176, 20, this.menu.get(3), 9);
            }
            case WATER_MILL -> {
                int h = this.menu.get(2);
                this.blit(x + 80, y + 36 + 14 - h, 176, 14 - h, 14, h);
            }
            case PUMP -> {
                int bolt = Math.min(14, this.menu.get(0) * 14 / 200);
                this.blit(x + 62, y + 36 + 14 - bolt, 176, 14 - bolt, 14, bolt);
                int fill = Math.min(41, this.menu.get(1) * 41 / PumpBlockEntity.CHARGE_TIME);
                this.blit(x + 99, y + 25 + 41 - fill, 176, 14 + 41 - fill, 12, fill);
            }
            case CANNER -> {
                int bolt = Math.min(14, this.menu.get(0) * 14 / CannerBlockEntity.LENGTH);
                this.blit(x + 31, y + 27 + 14 - bolt, 176, 14 - bolt, 14, bolt);
                int length = Math.max(1, this.menu.get(2));
                this.blit(x + 74, y + 36, 176, 14, Math.min(34, this.menu.get(1) * 34 / length), 13);
            }
            case MINER -> {
                int bolt = Math.min(14, this.menu.get(0) * 14 / 1000);
                this.blit(x + 81, y + 41 + 14 - bolt, 176, 14 - bolt, 14, bolt);
            }
            case ELECTROLYZER -> {
                int w = Math.min(24, (this.menu.get(0) * 24 + ElectrolyzerBlockEntity.CELL_ENERGY - 1) / ElectrolyzerBlockEntity.CELL_ENERGY);
                this.blit(x + 79, y + 34, 176, this.menu.get(1) == 2 ? 16 : 0, w, 16);
            }
            case WIND_MILL -> {
                int wind = this.menu.get(2);
                int heat = this.menu.get(3);
                this.blit(x + 80, y + 45 + 14 - wind, 176, 14 - wind, 14, wind);
                this.blit(x + 80, y + 45 + 14 - heat, 176, 28 - heat, 14, heat);
            }
            case MACHINE -> {
                this.drawEnergy(x + 56, y + 36);
                int v = 14 + 17 * this.progressIcon();
                this.blit(x + 80, y + 35, 176, v, 24, 17);
                this.blit(x + 80, y + 35, 200, v, this.menu.progress(), 17);
                if (this.hasExperienceButton()) {
                    this.blit(x + 6, y + 50, 224, 0, 20, 20);
                }
            }
            case INDUCTION -> {
                int bolt = Math.min(14, this.menu.energy() * 14 / InductionFurnaceBlockEntity.MAX_HEAT);
                this.blit(x + 56, y + 36 + 14 - bolt, 176, 14 - bolt, 14, bolt);
                int arrow = Math.min(24, this.menu.get(2) * 24 / InductionFurnaceBlockEntity.LENGTH);
                this.blit(x + 80, y + 35, 176, 14, arrow, 17);
            }
            case IRON_FURNACE -> {
                int fuel = this.menu.get(0);
                int total = this.menu.get(1);
                if (fuel > 0 && total > 0) {
                    int h = Math.max(1, Math.min(14, (int) Math.ceil(14.0 * fuel / total)));
                    this.blit(x + 56, y + 36 + 14 - h, 176, 14 - h, 14, h);
                }
                this.blit(x + 80, y + 35, 176, 14, this.menu.progress(), 17);
                this.blit(x + 6, y + 50, 176, 31, 20, 20);
            }
        }
    }

    /** Fills from the bottom like IC2's bolt; the buffer size comes from the server as upgrades change it. */
    private void drawEnergy(int x, int y) {
        int capacity = this.menu.capacity();
        if (capacity > 0 && this.menu.energy() > 0) {
            int h = Math.max(1, Math.min(14, (int) Math.ceil(14.0 * this.menu.energy() / capacity)));
            this.blit(x, y + 14 - h, 176, 14 - h, 14, h);
        }
    }

    /** Arrow, crusher, press, drop or shredder, matching what the machine does. */
    private int progressIcon() {
        if (this.menu.machine instanceof StandardMachineBlockEntity machine) {
            return switch (machine.recipes) {
                case "macerator" -> 1;
                case "compressor" -> 2;
                case "extractor" -> 3;
                case StandardMachineBlockEntity.RECYCLER -> 4;
                default -> 0;
            };
        }
        return 0;
    }

    private boolean hasExperienceButton() {
        return this.menu.kind == MachineMenu.Kind.IRON_FURNACE
                || this.menu.machine instanceof StandardMachineBlockEntity machine && machine.hasExperience();
    }

    private static int bar(double energy, double capacity) {
        return capacity <= 0.0 ? 0 : (int) Math.round(24.0 * Math.min(1.0, energy / capacity));
    }

    private void drawLabels() {
        switch (this.menu.kind) {
            case STORAGE -> {
                this.text(Component.translatable("gui.industriallegacy.storage.armor"), 8, 74, STORAGE_TEXT);
                this.text(Component.translatable("gui.industriallegacy.storage.level"), 79, 24, STORAGE_TEXT);
                if (this.menu.machine instanceof StorageBlockEntity storage) {
                    int energy = (int) Math.min(this.menu.energy(), storage.capacity());
                    this.text(Component.literal(" " + energy), 110, 34, STORAGE_TEXT);
                    this.text(Component.literal("/" + (int) storage.capacity()), 110, 44, STORAGE_TEXT);
                    this.text(Component.translatable("gui.industriallegacy.storage.output", (int) storage.output()), 85, 59, STORAGE_TEXT);
                }
            }
            case TRANSFORMER -> {
                this.text(Component.translatable("gui.industriallegacy.transformer.output"), 8, 28, LABEL);
                this.text(Component.translatable("gui.industriallegacy.transformer.input"), 8, 44, LABEL);
                if (this.menu.machine instanceof TransformerBlockEntity transformer) {
                    boolean up = this.menu.get(1) == 1;
                    int tier = transformer.tier();
                    int out = (int) EnergyTier.power(up ? tier + 1 : tier);
                    int in = (int) EnergyTier.power(up ? tier : tier + 1);
                    this.text(Component.translatable("gui.industriallegacy.eu_per_tick", out), 52, 28, VALUE);
                    this.text(Component.translatable("gui.industriallegacy.eu_per_tick", in), 52, 44, VALUE);
                }
                for (int i = 0; i < 3; i++) {
                    Component label = Component.translatable("gui.industriallegacy.transformer.mode" + i);
                    this.text(label, 7 + (144 - this.font.width(label)) / 2, 71 + 20 * i, BUTTON_TEXT);
                }
            }
            case INDUCTION -> {
                this.text(Component.translatable("gui.industriallegacy.induction.heat"), 10, 36, LABEL);
                this.text(Component.literal(this.menu.get(3) * 100 / InductionFurnaceBlockEntity.MAX_HEAT + "%"), 10, 46, LABEL);
            }
            default -> {
            }
        }
    }

    private void drawTooltips(int mouseX, int mouseY) {
        if (this.menu.kind == MachineMenu.Kind.STORAGE && this.over(mouseX, mouseY, 152, 4, 20, 20)) {
            this.tooltip(Component.translatable("gui.industriallegacy.storage.redstone" + this.menu.get(2)), mouseX, mouseY);
        } else if (this.menu.kind == MachineMenu.Kind.GENERATOR && this.over(mouseX, mouseY, 100, 39, 24, 9)) {
            this.tooltip(Component.literal(this.menu.energy() + " / 4000 EU"), mouseX, mouseY);
        } else if (this.menu.kind == MachineMenu.Kind.GEOTHERMAL && this.over(mouseX, mouseY, 66, 36, 14, 14)) {
            this.tooltip(Component.translatable("gui.industriallegacy.geothermal.lava", this.menu.get(4), GeothermalGeneratorBlockEntity.MAX_LAVA), mouseX, mouseY);
        } else if (this.menu.kind == MachineMenu.Kind.GEOTHERMAL && this.over(mouseX, mouseY, 89, 39, 24, 9)
                && this.menu.machine instanceof ElectricBlockEntity generator) {
            this.tooltip(Component.literal(this.menu.energy() + " / " + (int) generator.capacity() + " EU"), mouseX, mouseY);
        } else if (this.menu.kind == MachineMenu.Kind.WIND_MILL && this.over(mouseX, mouseY, 80, 45, 14, 14)) {
            String output = String.format(Locale.ROOT, "%.2f", this.menu.get(4) / 100.0);
            this.tooltip(Component.translatable("gui.industriallegacy.eu_per_tick", output), mouseX, mouseY);
        } else if (this.menu.kind == MachineMenu.Kind.PUMP && this.over(mouseX, mouseY, 62, 36, 14, 14)) {
            this.tooltip(Component.literal(this.menu.get(0) + " / 200 EU"), mouseX, mouseY);
        } else if (this.menu.kind == MachineMenu.Kind.PUMP && this.over(mouseX, mouseY, 99, 25, 12, 41)) {
            int percent = this.menu.get(1) * 100 / PumpBlockEntity.CHARGE_TIME;
            this.tooltip(Component.translatable("gui.industriallegacy.pump.progress", Math.min(100, percent)), mouseX, mouseY);
        } else if (this.menu.kind == MachineMenu.Kind.MINER && this.over(mouseX, mouseY, 81, 41, 14, 14)) {
            this.tooltip(Component.literal(this.menu.get(0) + " / 1000 EU"), mouseX, mouseY);
        } else if (this.menu.kind == MachineMenu.Kind.INDUCTION && this.over(mouseX, mouseY, 56, 36, 14, 14)) {
            this.tooltip(Component.literal(this.menu.energy() + " / " + InductionFurnaceBlockEntity.MAX_HEAT + " EU"), mouseX, mouseY);
        } else if (this.menu.kind == MachineMenu.Kind.CANNER && this.over(mouseX, mouseY, 31, 27, 14, 14)) {
            this.tooltip(Component.literal(this.menu.get(0) + " / 631 EU"), mouseX, mouseY);
        } else if (this.menu.kind == MachineMenu.Kind.CANNER && this.over(mouseX, mouseY, 74, 36, 34, 13)) {
            int percent = this.menu.get(1) * 100 / Math.max(1, this.menu.get(2));
            this.tooltip(Component.translatable("gui.industriallegacy.canner.progress", Math.min(100, percent)), mouseX, mouseY);
        } else if (this.menu.kind == MachineMenu.Kind.ELECTROLYZER && this.over(mouseX, mouseY, 79, 34, 24, 16)) {
            this.tooltip(Component.translatable("gui.industriallegacy.electrolyzer.mode" + this.menu.get(1), this.menu.get(0),
                    ElectrolyzerBlockEntity.CELL_ENERGY), mouseX, mouseY);
        } else if (this.energyGaugeAt(mouseX, mouseY)) {
            this.tooltip(Component.literal(this.menu.energy() + " / " + this.menu.capacity() + " EU"), mouseX, mouseY);
        } else if (this.hasExperienceButton() && this.over(mouseX, mouseY, 6, 50, 20, 20)) {
            this.tooltip(Component.translatable("gui.industriallegacy.collect_experience"), mouseX, mouseY);
        }
    }

    private boolean energyGaugeAt(int mouseX, int mouseY) {
        return this.menu.kind == MachineMenu.Kind.MACHINE && this.over(mouseX, mouseY, 56, 36, 14, 14);
    }

    private int buttonAt(double mouseX, double mouseY) {
        if (this.menu.kind == MachineMenu.Kind.STORAGE && this.over(mouseX, mouseY, 152, 4, 20, 20)) {
            return 0;
        }
        if (this.menu.kind == MachineMenu.Kind.TRANSFORMER) {
            for (int i = 0; i < 3; i++) {
                if (this.over(mouseX, mouseY, 7, 65 + 20 * i, 144, 20)) {
                    return i;
                }
            }
        }
        if (this.hasExperienceButton() && this.over(mouseX, mouseY, 6, 50, 20, 20)) {
            return 0;
        }
        return -1;
    }

    // ------------------------------------------------------------------ screen hooks

    @Override
    //? if <1.20 {
    /*protected void renderBg(PoseStack graphics, float partialTick, int mouseX, int mouseY) {
    *///?} else if <26.1 {
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
    //?} else {
    /*public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    *///?}
        this.g = graphics;
        this.drawBackground();
    }

    @Override
    //? if <1.20 {
    /*protected void renderLabels(PoseStack graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
    *///?} else if <26.1 {
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
    //?} else {
    /*protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
    *///?}
        this.g = graphics;
        this.drawLabels();
    }

    @Override
    //? if <1.20 {
    /*public void render(PoseStack graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    *///?} else if <1.20.6 {
    /*public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    *///?} else if <26.1 {
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    //?} else {
    /*public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    *///?}
        this.g = graphics;
        this.drawTooltips(mouseX, mouseY);
    }

    @Override
    //? if <1.21.11 {
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
    //?} else {
    /*public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
    *///?}
        int id = button == 0 ? this.buttonAt(mouseX, mouseY) : -1;
        if (id >= 0) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        //? if <1.21.11 {
        return super.mouseClicked(mouseX, mouseY, button);
        //?} else {
        /*return super.mouseClicked(event, doubleClick);
        *///?}
    }
}
