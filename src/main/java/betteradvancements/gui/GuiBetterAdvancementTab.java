package betteradvancements.gui;

import betteradvancements.advancements.BetterDisplayInfo;
import betteradvancements.advancements.BetterDisplayInfoRegistry;
import betteradvancements.config.SidebarAdvancementConfig;
import betteradvancements.reference.Resources;
import com.google.common.collect.Maps;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SideOnly(Side.CLIENT)
public class GuiBetterAdvancementTab extends Gui {
    public static boolean doFade = true;

    private final Minecraft minecraft;
    private final GuiScreenBetterAdvancements screen;
    private BetterAdvancementTabType type = BetterAdvancementTabType.ABOVE;
    private int index;
    private boolean tabVisible = true;
    private boolean firstOnPage;
    private boolean lastOnPage;
    private final Advancement advancement;
    private final DisplayInfo display;
    private final ItemStack icon;
    private final String title;
    private final GuiBetterAdvancement root;
    protected final Map<Advancement, GuiBetterAdvancement> guis = Maps.newLinkedHashMap();
    private final Map<String, GuiBetterAdvancement> guisById = new HashMap<>();
    private final BetterDisplayInfoRegistry betterDisplayInfos;

    protected int scrollX, scrollY;
    private int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
    private int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
    private float fade;
    private boolean centered;
    private boolean progressCountsDirty = true;
    private int completedCount;

    public GuiBetterAdvancementTab(Minecraft mc, GuiScreenBetterAdvancements guiScreenBetterAdvancements, BetterAdvancementTabType type, int index, Advancement advancement, DisplayInfo displayInfo) {
        this.minecraft = mc;
        this.screen = guiScreenBetterAdvancements;
        this.advancement = advancement;
        this.display = displayInfo;
        this.icon = displayInfo.getIcon();
        this.title = displayInfo.getTitle().getFormattedText();
        this.betterDisplayInfos = new BetterDisplayInfoRegistry(advancement);
        this.root = new GuiBetterAdvancement(this, mc, advancement, displayInfo);
        this.addGuiAdvancement(this.root, advancement);
    }

    public Advancement getAdvancement() {
        return this.advancement;
    }

    public String getTitle() {
        return this.title;
    }

    public void drawTab(int left, int top, int width, int height, boolean selected) {
        if (!this.tabVisible) return;
        ResourceLocation texture = Resources.Gui.tab(this.isComplete(), selected, this.firstOnPage, this.lastOnPage);
        this.minecraft.getTextureManager().bindTexture(texture);
        drawModalRectWithCustomSizedTexture(
            left + this.type.getX(this.index, width, height),
            top + this.type.getY(this.index, width, height),
            0.0F, 0.0F, BetterAdvancementTabType.WIDTH, BetterAdvancementTabType.HEIGHT,
            BetterAdvancementTabType.WIDTH, BetterAdvancementTabType.HEIGHT);
    }

    public void drawIcon(int left, int top,int width, int height, RenderItem renderItem) {
        if (!this.tabVisible) return;
        this.type.drawIcon(left, top, width, height, this.index, renderItem, this.icon);
    }

    public void drawContents(int width, int height) {
        if (!this.centered) {
            this.scrollX = (width - (this.maxX + this.minX)) / 2;
            this.scrollY = (height - (this.maxY + this.minY)) / 2;
            this.centered = true;
        }

        GlStateManager.depthFunc(518);
        drawRect(0, 0, width, height, -16777216);
        GlStateManager.depthFunc(515);
        ResourceLocation resourcelocation = this.display.getBackground();

        if (resourcelocation != null) {
            this.minecraft.getTextureManager().bindTexture(resourcelocation);
        } else {
            this.minecraft.getTextureManager().bindTexture(TextureManager.RESOURCE_LOCATION_EMPTY);
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        int i = this.scrollX % 16;
        int j = this.scrollY % 16;

        int k = -1;
        for (; k <= 1 + width / 16; k++) {
            int l = -1;
            for (;l <= height / 16; l++) {
                drawModalRectWithCustomSizedTexture(i + 16 * k, j + 16 * l, 0.0F, 0.0F, 16, 16, 16.0F, 16.0F);
            }
            drawModalRectWithCustomSizedTexture(i + 16 * k, j + 16 * l, 0.0F, 0.0F, 16, height % 16, 16.0F, 16.0F);
        }


        this.root.drawConnectivity(this.scrollX, this.scrollY, true);
        this.root.drawConnectivity(this.scrollX, this.scrollY, false);
        this.root.draw(this.scrollX, this.scrollY);
    }

    public void drawToolTips(int mouseX, int mouseY, int left, int top, int width, int height) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, 0.0F, 200.0F);
        drawRect(0, 0, width, height, MathHelper.floor(this.fade * 255.0F) << 24);
        boolean flag = false;

        if (mouseX > 0 && mouseX < width && mouseY > 0 && mouseY < height) {
            for (GuiBetterAdvancement guiBetterAdvancement : this.guis.values()) {
                if (guiBetterAdvancement.isMouseOver(this.scrollX, this.scrollY, mouseX, mouseY)) {
                    flag = true;
                    guiBetterAdvancement.drawHover(this.scrollX, this.scrollY, this.fade, left, top);
                    break;
                }
            }
        }

        GlStateManager.popMatrix();

        if (doFade && flag) {
            this.fade = MathHelper.clamp(this.fade + 0.02F, 0.0F, 0.3F);
        } else {
            this.fade = MathHelper.clamp(this.fade - 0.04F, 0.0F, 1.0F);
        }
    }

    public boolean isMouseOver(int left, int top, int width, int height, int mouseX, int mouseY) {
        return this.tabVisible && this.type.isMouseOver(left, top, width, height, this.index, mouseX, mouseY);
    }

    @Nullable
    public static GuiBetterAdvancementTab create(Minecraft mc, GuiScreenBetterAdvancements guiScreenBetterAdvancements, int index, Advancement advancement, int width, int height) {
        if (advancement.getDisplay() == null) {
            return null;
        } else {
            return new GuiBetterAdvancementTab(mc, guiScreenBetterAdvancements, BetterAdvancementTabType.ABOVE, index, advancement, advancement.getDisplay());

        }
    }

    public void scroll(int scrollX, int scrollY, int width, int height) {
        int leftAlignedX = -this.minX;
        int rightAlignedX = width - this.maxX;
        int topAlignedY = -this.minY;
        int bottomAlignedY = height - this.maxY;
        this.scrollX = MathHelper.clamp(this.scrollX + scrollX,
            Math.min(leftAlignedX, rightAlignedX), Math.max(leftAlignedX, rightAlignedX));
        this.scrollY = MathHelper.clamp(this.scrollY + scrollY,
            Math.min(topAlignedY, bottomAlignedY), Math.max(topAlignedY, bottomAlignedY));
    }

    public void addAdvancement(Advancement advancement) {
        if (advancement.getDisplay() != null) {
            GuiBetterAdvancement guiBetterAdvancement = new GuiBetterAdvancement(this, this.minecraft, advancement, advancement.getDisplay());
            this.addGuiAdvancement(guiBetterAdvancement, advancement);
        }
    }

    private void addGuiAdvancement(GuiBetterAdvancement guiBetterAdvancement, Advancement advancement) {
        this.guis.put(advancement, guiBetterAdvancement);
        this.guisById.put(advancement.getId().toString(), guiBetterAdvancement);
        this.progressCountsDirty = true;
        int left = guiBetterAdvancement.getX();
        int right = left + 28;
        int top = guiBetterAdvancement.getY();
        int bottom = top + 27;
        this.minX = Math.min(this.minX, left);
        this.maxX = Math.max(this.maxX, right);
        this.minY = Math.min(this.minY, top);
        this.maxY = Math.max(this.maxY, bottom);

        // AdvancementList delivers parents before children, so only the newly
        // inserted node needs linking. Rechecking the full tab here was O(n^2).
        guiBetterAdvancement.attachToParent();
    }

    @Nullable
    public GuiBetterAdvancement getAdvancementGui(Advancement advancement) {
        return this.guis.get(advancement);
    }

    public GuiScreenBetterAdvancements getScreen() {
        return this.screen;
    }

    public BetterDisplayInfo getBetterDisplayInfo(Advancement advancement) {
        return betterDisplayInfos.get(advancement);
    }

    public void setTabLayout(BetterAdvancementTabType type, int index, boolean visible, boolean first, boolean last) {
        this.type = type;
        this.index = index;
        this.tabVisible = visible;
        this.firstOnPage = first;
        this.lastOnPage = last;
    }

    public boolean isComplete() {
        return !this.guis.isEmpty() && getCompletedCount() == this.guis.size();
    }

    public int getCompletedCount() {
        if (this.progressCountsDirty) {
            this.completedCount = 0;
            for (GuiBetterAdvancement gui : this.guis.values()) if (gui.isDone()) this.completedCount++;
            this.progressCountsDirty = false;
        }
        return this.completedCount;
    }

    void invalidateProgressCounts() {
        this.progressCountsDirty = true;
    }

    public int getTotalCount() {
        return this.guis.size();
    }

    public List<GuiBetterAdvancement> getVisibleAdvancements(boolean completed) {
        List<GuiBetterAdvancement> result = new ArrayList<>();
        List<String> order = SidebarAdvancementConfig.getOrder(this.getSidebarCategoryId());
        if (order == null) {
            // Invalid configuration: retain the old behavior without overwriting it.
            for (GuiBetterAdvancement gui : this.guis.values()) {
                if (gui.isVisible() && gui.isDone() == completed) result.add(gui);
            }
            return result;
        }

        for (String id : order) {
            GuiBetterAdvancement gui = this.guisById.get(id);
            if (gui == null) continue;
            if (gui.isVisible() && gui.isDone() == completed) result.add(gui);
        }
        return result;
    }

    public String getSidebarCategoryId() {
        ResourceLocation id = this.advancement.getId();
        String path = id.getPath();
        if (path.endsWith("/root")) path = path.substring(0, path.length() - 5);
        return id.getNamespace() + ":" + path;
    }

    public List<String> getSidebarAdvancementIds() {
        List<String> ids = new ArrayList<>();
        for (Advancement entry : this.guis.keySet()) ids.add(entry.getId().toString());
        return ids;
    }

    public void centerOn(GuiBetterAdvancement gui, int viewportWidth, int viewportHeight) {
        // Advancement frames are rendered three pixels to the right of their logical X.
        this.scrollX = viewportWidth / 2 - gui.getX() - GuiBetterAdvancement.ADVANCEMENT_SIZE / 2 - 3;
        this.scrollY = viewportHeight / 2 - gui.getY() - GuiBetterAdvancement.ADVANCEMENT_SIZE / 2;
        this.centered = true;
    }
}
