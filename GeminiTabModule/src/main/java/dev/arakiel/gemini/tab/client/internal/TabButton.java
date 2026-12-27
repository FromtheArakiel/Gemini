package dev.arakiel.gemini.tab.client.internal;

import dev.arakiel.gemini.tab.TabDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

public final class TabButton extends Button {
    private final TabNavigator navigator;
    private final TabDefinition definition;
    private final TabSprites sprites;
    private final Component title;
    private final boolean selected;
    private final int slot;
    private final int page;
    private final TabHoverAnimation hover = new TabHoverAnimation();

    TabButton(
            TabNavigator navigator,
            TabDefinition definition,
            TabSprites sprites,
            Component title,
            boolean selected,
            int slot,
            int page,
            int x,
            int y
    ) {
        super(x, y, sprites.width(), sprites.height(), title, button -> navigator.activate(definition), DEFAULT_NARRATION);
        this.navigator = navigator;
        this.definition = definition;
        this.sprites = sprites;
        this.title = title;
        this.selected = selected;
        this.slot = slot;
        this.page = page;
    }

    public boolean selected() {
        return this.selected;
    }

    int page() {
        return this.page;
    }

    public void renderBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        float brightness = this.hover.brightness(this.isMouseOver(mouseX, mouseY), System.nanoTime());
        this.sprites.draw(graphics, this.getX(), this.getY(), this.selected, this.slot, brightness);
        this.sprites.drawIcon(graphics, this.getX(), this.getY(), this::renderIcon);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        if (this.isVisible() && this.selected) {
            this.renderBackground(graphics, mouseX, mouseY);
        }
        if (this.isVisible() && this.isHovered()) {
            graphics.setTooltipForNextFrame(Minecraft.getInstance().font, this.title, mouseX, mouseY);
        }
    }

    private void renderIcon(GuiGraphicsExtractor graphics, int x, int y) {
        if (this.definition == null) {
            graphics.fakeItem(Items.CRAFTING_TABLE.getDefaultInstance(), x, y);
        } else {
            this.definition.icon().render(graphics, x, y);
        }
    }
}
