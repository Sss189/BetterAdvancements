package betteradvancements.gui;

import net.minecraft.client.gui.advancements.AdvancementTabType;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.item.ItemStack;

public class BetterAdvancementTabType {
    public static final int WIDTH = 28;
    public static final int HEIGHT = 32;
    public static final BetterAdvancementTabType ABOVE = new BetterAdvancementTabType(AdvancementTabType.ABOVE);
    public static final BetterAdvancementTabType BELOW = new BetterAdvancementTabType(AdvancementTabType.BELOW);

    private final AdvancementTabType tabType;

    private BetterAdvancementTabType(AdvancementTabType tabType) {
        this.tabType = tabType;
    }

    public void drawIcon(int left, int top, int width, int height, int index, RenderItem renderItem, ItemStack stack) {
        int i = left + this.getX(index, width, height);
        int j = top + this.getY(index, width, height);

        switch (tabType)
        {
            case ABOVE:
                i += 6;
                j += 9;
                break;
            case BELOW:
                i += 6;
                j += 6;
                break;
        }

        renderItem.renderItemAndEffectIntoGUI(null, stack, i, j);
    }

    public int getX(int index, int width, int height) {
        index %= getMax(width, height);
        switch (tabType)
        {
            case ABOVE:
                return (WIDTH + 3) * index;
            case BELOW:
                return (WIDTH + 3) * index;
            default:
                throw new UnsupportedOperationException("Don't know what this tab type is!" + this);
        }
    }

    public int getY(int index, int width, int height) {
        index %= getMax(width, height);
        switch (tabType)
        {
            case ABOVE:
                return -HEIGHT + 4;
            case BELOW:
                return height - 4;
            default:
                throw new UnsupportedOperationException("Don't know what this tab type is!" + this);
        }
    }

    public boolean isMouseOver(int left, int top, int width, int height, int index, int mouseX, int mouseY) {
        int i = left + this.getX(index, width, height);
        int j = top + this.getY(index, width, height);
        return mouseX > i && mouseX < i + WIDTH && mouseY > j && mouseY < j + HEIGHT;
    }

    private int getMax(int width, int height) {
        switch (tabType) {
            case ABOVE:
            case BELOW:
                return Math.max(1, (width - WIDTH) / 31 + 1);
            default:
                return tabType.getMax();
        }
    }
}
