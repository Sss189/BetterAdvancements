package betteradvancements.gui;

import betteradvancements.api.event.AdvancementMovedEvent;
import betteradvancements.config.SidebarAdvancementConfig;
import betteradvancements.reference.Resources;
import betteradvancements.util.RenderUtil;
import com.google.common.collect.Maps;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.multiplayer.ClientAdvancementManager;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.network.play.client.CPacketSeenAdvancements;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@SideOnly(Side.CLIENT)
public class GuiScreenBetterAdvancements extends GuiScreen implements ClientAdvancementManager.IListener {
    private static final int WIDTH = 252, HEIGHT = 140, CORNER_SIZE = 30;
    private static final int MIN_WIDTH = 96, MIN_HEIGHT = 80;
    private static final int SIDE = 42, PADDING = 9;
    private static final int HORIZONTAL_MARGIN = 30, TOP_MARGIN = 40, BOTTOM_MARGIN = 30;
    private static final int TOP_PAGE_ARROW_Y = -18, BOTTOM_PAGE_ARROW_Y = 6;
    private static final int SHORTCUT_TOP_OFFSET = 7, SHORTCUT_STRIDE = 21, SHORTCUT_HEIGHT = 20;
    private static final int SHORTCUT_BADGE_HEIGHT = 16;
    private static final int MAX_ADVANCEMENT_GUI_SCALE = 4;
    private static final float MIN_ZOOM = 1, MAX_ZOOM = 2, ZOOM_STEP = 0.2F;
    private final ClientAdvancementManager clientAdvancementManager;
    private final Map<Advancement, GuiBetterAdvancementTab> tabs = Maps.newLinkedHashMap();
    private GuiBetterAdvancementTab selectedTab;
    private int scrollMouseX, scrollMouseY;
    private float zoom = MIN_ZOOM;
    private boolean isScrolling;
    public static int uiScaling;
    public static boolean DEBUG = false;
    public static boolean orderTabsAlphabetically = false;
    private GuiBetterAdvancement advConnectedToMouse = null;
    private int incompletePage, completePage;
    private final ResourceLocation initialTarget;
    private int windowWidth = WIDTH;
    private int windowHeight = HEIGHT;
    private int windowLeft;
    private int windowTop;
    /**
     * Retained with their original names and meaning for mods which mix into Better Advancements.
     * CTA 1.2.2 shadows/accesses these fields and derives the content viewport by subtracting
     * the original 60 horizontal and 70 vertical border pixels.
     */
    protected int internalWidth;
    protected int internalHeight;
    private float screenRenderScale = 1.0F;
    private int logicalWidth;
    private int logicalHeight;

    public GuiScreenBetterAdvancements(ClientAdvancementManager clientAdvancementManager) {
        this(clientAdvancementManager, null);
    }

    public GuiScreenBetterAdvancements(ClientAdvancementManager clientAdvancementManager, @Nullable ResourceLocation initialTarget) {
        this.clientAdvancementManager = clientAdvancementManager;
        this.initialTarget = initialTarget;
    }

    int getWindowWidth() {
        return this.windowWidth;
    }

    int getWindowHeight() {
        return this.windowHeight;
    }

    /** Fit a whole row of 28px tabs separated by 3px, with both end tabs flush. */
    private int fitWindowWidth(int availableWidth) {
        if (availableWidth < MIN_WIDTH) return MIN_WIDTH;
        int slots = Math.max(1, (availableWidth + 3) / 31);
        return Math.max(MIN_WIDTH, slots * 31 - 3);
    }

    /**
     * Adds the buttons (and other controls) to the screen in question. Called when the GUI is displayed and when the
     * window resizes, the buttonList is cleared beforehand.
     */
    public void initGui() {
        long initStarted = System.nanoTime();
        int minecraftScale = new ScaledResolution(this.mc).getScaleFactor();
        int advancementScale = Math.min(minecraftScale, MAX_ADVANCEMENT_GUI_SCALE);
        this.screenRenderScale = advancementScale / (float) minecraftScale;
        this.logicalWidth = (int) Math.ceil(this.width / this.screenRenderScale);
        this.logicalHeight = (int) Math.ceil(this.height / this.screenRenderScale);

        int internalWidth = this.logicalWidth * uiScaling / 100;
        int internalHeight = this.logicalHeight * uiScaling / 100;
        int responsiveWidth = internalWidth - 2 * HORIZONTAL_MARGIN;
        int responsiveHeight = internalHeight - TOP_MARGIN - BOTTOM_MARGIN;
        this.windowWidth = fitWindowWidth(responsiveWidth);
        this.windowHeight = Math.max(MIN_HEIGHT, responsiveHeight);
        this.windowLeft = (this.logicalWidth - this.windowWidth) / 2;
        this.windowTop = responsiveHeight >= MIN_HEIGHT
            ? TOP_MARGIN + (this.logicalHeight - internalHeight) / 2
            : (this.logicalHeight - this.windowHeight) / 2;
        // Preserve the original Better Advancements binary contract used by CTA's mixins.
        this.internalWidth = this.windowWidth + 2 * 30;
        this.internalHeight = this.windowHeight + 40 + 30;
        this.tabs.clear();
        this.selectedTab = null;
        this.clientAdvancementManager.setListener(this);
        SidebarAdvancementConfig.synchronize(this.tabs.values());

        if (this.initialTarget != null) {
            Advancement target = this.clientAdvancementManager.getAdvancementList().getAdvancement(this.initialTarget);
            GuiBetterAdvancement targetGui = target == null ? null : getAdvancementGui(target);
            GuiBetterAdvancementTab targetTab = target == null ? null : getTab(target);
            if (targetGui != null && targetTab != null) {
                this.clientAdvancementManager.setSelectedTab(targetTab.getAdvancement(), true);
                targetTab.centerOn(targetGui, this.windowWidth - 2 * PADDING, this.windowHeight - 3 * PADDING);
            }
        }

        if (this.selectedTab == null && !this.tabs.isEmpty()) {
            this.selectedTab = this.tabs.values().iterator().next();
            this.clientAdvancementManager.setSelectedTab(this.selectedTab.getAdvancement(), true);
        } else {
            this.clientAdvancementManager.setSelectedTab(this.selectedTab == null ? null : this.selectedTab.getAdvancement(), true);
        }

        int advancementCount = 0;
        for (GuiBetterAdvancementTab tab : this.tabs.values()) advancementCount += tab.getTotalCount();
        betteradvancements.BetterAdvancements.LOGGER.info(
            "Advancement GUI initialized with {} tabs and {} displayed advancements in {} ms",
            this.tabs.size(), advancementCount, (System.nanoTime() - initStarted) / 1_000_000L);
    }

    /**
     * Called when the screen is unloaded. Used to disable keyboard repeat events
     */
    public void onGuiClosed() {
        this.clientAdvancementManager.setListener(null);
        NetHandlerPlayClient nethandlerplayclient = this.mc.getConnection();

        if (nethandlerplayclient != null) {
            nethandlerplayclient.sendPacket(CPacketSeenAdvancements.closedScreen());
        }
    }

    /**
     * Called when the mouse is clicked. Args : mouseX, mouseY, clickedButton
     */
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        mouseX = toLogicalCoordinate(mouseX);
        mouseY = toLogicalCoordinate(mouseY);

        if (mouseButton == 0) {
            int left = this.windowLeft;
            int top = this.windowTop;
            int right = left + this.windowWidth;
            int bottom = top + this.windowHeight;
            layoutTabs(right - left);

            if (handlePageArrowClick(mouseX, mouseY, left, top, right, bottom)) return;

            GuiBetterAdvancement shortcut = findShortcut(mouseX, mouseY, left, top, right, bottom);
            if (shortcut != null && this.selectedTab != null) {
                this.selectedTab.centerOn(shortcut, right - left - 2 * PADDING, bottom - top - 3 * PADDING);
                return;
            }
            for (GuiBetterAdvancementTab guiBetterAdvancementTab : this.tabs.values()) {
                if (guiBetterAdvancementTab.isMouseOver(left, top, this.windowWidth, this.windowHeight, mouseX, mouseY)) {
                    this.clientAdvancementManager.setSelectedTab(guiBetterAdvancementTab.getAdvancement(), true);
                    break;
                }
            }
        }

        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getDWheel();
        if (wheel < 0 && zoom > MIN_ZOOM) {
            zoom -= ZOOM_STEP;
        } else if (wheel > 0 && zoom < MAX_ZOOM) {
            zoom += ZOOM_STEP;
        }
    }

    /**
     * Fired when a key is typed (except F11 which toggles full screen). This is the equivalent of
     * KeyListener.keyTyped(KeyEvent e). Args : character (character on the key), keyCode (lwjgl Keyboard key code)
     */
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == this.mc.gameSettings.keyBindAdvancements.getKeyCode()) {
            this.mc.displayGuiScreen(null);
            this.mc.setIngameFocus();
        } else {
            super.keyTyped(typedChar, keyCode);
        }
    }

    /**
     * Draws the screen and all the components in it.
     */
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int logicalMouseX = toLogicalCoordinate(mouseX);
        int logicalMouseY = toLogicalCoordinate(mouseY);

        GlStateManager.pushMatrix();
        try {
            GlStateManager.scale(this.screenRenderScale, this.screenRenderScale, 1.0F);
            drawScaledScreen(logicalMouseX, logicalMouseY, partialTicks);
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private int toLogicalCoordinate(int coordinate) {
        return (int) Math.floor(coordinate / this.screenRenderScale);
    }

    private void drawScaledScreen(int mouseX, int mouseY, float partialTicks) {
        int left = this.windowLeft;
        int top = this.windowTop;
        int right = left + this.windowWidth;
        int bottom = top + this.windowHeight;

        if (Mouse.isButtonDown(0) && !this.isScrolling) {
            if (this.advConnectedToMouse == null) {
                boolean inGui = mouseX < right - PADDING && mouseX > left + PADDING
                    && mouseY < bottom - PADDING && mouseY > top + 2 * PADDING;
                if (this.selectedTab != null && inGui) {
                    for (GuiBetterAdvancement guiBetterAdvancement : this.selectedTab.guis.values()) {
                        if (guiBetterAdvancement.isMouseOver(this.selectedTab.scrollX, this.selectedTab.scrollY, mouseX - left - PADDING, mouseY - top - 2*PADDING)) {
                            
                            if (guiBetterAdvancement.betterDisplayInfo.allowDragging())
                            {
                                this.advConnectedToMouse = guiBetterAdvancement;
                                break;
                            }
                        }
                    }
                }
            }
            else {
                int moveX = mouseX - this.scrollMouseX;
                int moveY = mouseY - this.scrollMouseY;
                
                this.advConnectedToMouse.x = this.advConnectedToMouse.x + moveX;
                this.advConnectedToMouse.y = this.advConnectedToMouse.y + moveY;
            }
        }
        else {
            if (this.advConnectedToMouse != null) {
                //Create and post event for the advancement movement
                final AdvancementMovedEvent event = new AdvancementMovedEvent(advConnectedToMouse);
                MinecraftForge.EVENT_BUS.post(event);
            }
            this.advConnectedToMouse = null;
        }
        
        if (Mouse.isButtonDown(0)) {
            if (this.advConnectedToMouse == null) {
                if (!this.isScrolling) {
                    this.isScrolling = true;
                } else if (this.selectedTab != null) {
                    this.selectedTab.scroll(mouseX - this.scrollMouseX, mouseY - this.scrollMouseY,
                        this.windowWidth - 3 * PADDING, this.windowHeight - 3 * PADDING);
                }
            }
            this.scrollMouseX = mouseX;
            this.scrollMouseY = mouseY;
        } else {
            this.isScrolling = false;
        }

        this.drawShortcutBadges(left, top, right, bottom);
        this.renderInside(mouseX, mouseY, left, top, right, bottom);
        this.renderWindow(left, top, right, bottom);
        //Don't draw tool tips if dragging an advancement
        if (this.advConnectedToMouse == null) {
            this.renderToolTips(mouseX, mouseY, left, top, right, bottom);
        }
        
        //Draw guide lines to all advancements at 45 or 90 degree angles.
        if (this.advConnectedToMouse != null)
        {
            for (GuiBetterAdvancement guiBetterAdvancement : this.selectedTab.guis.values()) {
                if (guiBetterAdvancement != this.advConnectedToMouse)
                {
                    int x1 = guiBetterAdvancement.x + left + PADDING + this.selectedTab.scrollX + 3;
                    int x2 = this.advConnectedToMouse.x + left + PADDING + this.selectedTab.scrollX + 3;
                    int y1 = guiBetterAdvancement.y + top + 2 * PADDING + this.selectedTab.scrollY;
                    int y2 = this.advConnectedToMouse.y + top + 2 * PADDING + this.selectedTab.scrollY;
                    int centerX1 = guiBetterAdvancement.x + left + PADDING + this.selectedTab.scrollX + 3 + GuiBetterAdvancement.ADVANCEMENT_SIZE / 2;
                    int centerX2 = this.advConnectedToMouse.x + left + PADDING + this.selectedTab.scrollX + 3 + GuiBetterAdvancement.ADVANCEMENT_SIZE / 2;
                    int centerY1 = guiBetterAdvancement.y + top + 2 * PADDING + this.selectedTab.scrollY + GuiBetterAdvancement.ADVANCEMENT_SIZE / 2;
                    int centerY2 = this.advConnectedToMouse.y + top + 2 * PADDING + this.selectedTab.scrollY + GuiBetterAdvancement.ADVANCEMENT_SIZE / 2;
                    double degrees = Math.toDegrees(Math.atan2(centerX1 - centerX2, centerY1 - centerY2));
                    if (degrees < 0)
                    {
                        degrees += 360;
                    }
                    
                    if (guiBetterAdvancement.x == this.advConnectedToMouse.x)
                    {
                        if (y1 > y2)
                        {
                            //Draw right
                            RenderUtil.drawRect(x1, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x2, y2, 1, 0x00FF00);
                            //Draw bottom for bottom
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x2, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            //Draw top for bottom
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1, x2, y1, 1, 0x00FF00);
                            //Draw bottom for top
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x2, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            //Draw top for top
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2, x2, y2, 1, 0x00FF00);
                            //Draw left
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2, 1, 0x00FF00);
                        }
                        else
                        {
                            //Draw right
                            RenderUtil.drawRect(x1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x2, y1, 1, 0x00FF00);
                            //Draw bottom for bottom
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x2, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            //Draw top for bottom
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2, x2, y2, 1, 0x00FF00);
                            //Draw bottom for top
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x2, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            //Draw top for top
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1, x2, y1, 1, 0x00FF00);
                            //Draw left
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1, 1, 0x00FF00);
                        }
                    }
                    if (guiBetterAdvancement.y == this.advConnectedToMouse.y)
                    {
                        if (x1 > x2)
                        {
                            //Draw top
                            RenderUtil.drawRect(x2, y1, x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2, 1, 0x00FF00);
                            //Draw left for right
                            RenderUtil.drawRect(x1, y1, x1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            //Draw right for right
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1, x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            //Draw left for left
                            RenderUtil.drawRect(x2, y1, x2, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            //Draw right for left
                            RenderUtil.drawRect(x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1, x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            //Draw bottom
                            RenderUtil.drawRect(x2, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                        }
                        else
                        {
                            //Draw left
                            RenderUtil.drawRect(x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1, x1, y2, 1, 0x00FF00);
                            //Draw left for right
                            RenderUtil.drawRect(x2, y1, x2, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            //Draw right for right
                            RenderUtil.drawRect(x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1, x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            //Draw left for left
                            RenderUtil.drawRect(x1, y1, x1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            //Draw right for left
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1, x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            //Draw right
                            RenderUtil.drawRect(x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                        }
                    }
                    if (degrees == 45 || degrees == 135 || degrees == 225 || degrees == 315)
                    {
                        //Draw lines around each advancement
                        //First
                        //Top
                        RenderUtil.drawRect(x1, y1, x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1, 1, 0x00FF00);
                        //Bottom
                        RenderUtil.drawRect(x1, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                        //Left
                        RenderUtil.drawRect(x1, y1, x1, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                        //Right
                        RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1, x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                        //Second
                        //Top
                        RenderUtil.drawRect(x2, y2, x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2, 1, 0x00FF00);
                        //Bottom
                        RenderUtil.drawRect(x2, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                        //Left
                        RenderUtil.drawRect(x2, y2, x2, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                        //Right
                        RenderUtil.drawRect(x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2, x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);                        
                        
                        if (degrees == 45 || degrees == 225)
                        {
                            RenderUtil.drawRect(x1, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x2, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1, x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2, 1, 0x00FF00);
                        }
                        else if (degrees == 135 || degrees == 315)
                        {
                            RenderUtil.drawRect(x1, y1, x2, y2, 1, 0x00FF00);
                            RenderUtil.drawRect(x1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y1 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, x2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, y2 + GuiBetterAdvancement.ADVANCEMENT_SIZE - 1, 1, 0x00FF00);
                        }
                    }
                }
            }
        }

        if (GuiScreenBetterAdvancements.DEBUG && this.selectedTab != null
            && mouseX < right - PADDING && mouseX > left + PADDING
            && mouseY < bottom - PADDING && mouseY > top + PADDING * 2) {
            //If dragging an advancement, draw coordinates of advancement being moved instead of mouse coordinates
            if (this.advConnectedToMouse != null) {
                //-3 and -1 are needed to have the coordinates be rendered where the advancement starts being rendered, rather than its real position.
                int currentX = this.advConnectedToMouse.x + left + PADDING + this.selectedTab.scrollX + 3 + 1;
                int currentY = this.advConnectedToMouse.y + top + 2 * PADDING + this.selectedTab.scrollY - fontRenderer.FONT_HEIGHT + 1;

                fontRenderer.drawString(this.advConnectedToMouse.x + "," + this.advConnectedToMouse.y, currentX, currentY, 0x000000, false);
            } else {
                //Draws a string containing the current position above the mouse. Locked to inside the advancement window.
                int xMouse = mouseX - left - PADDING;
                int yMouse = mouseY - top - 2 * PADDING;
                //-3 and -1 are needed to have the position be where the advancement starts being rendered, rather than its real position.
                int currentX = xMouse - this.selectedTab.scrollX - 3 - 1;
                int currentY = yMouse - this.selectedTab.scrollY - 1;

                fontRenderer.drawString(currentX + "," + currentY, mouseX, mouseY - fontRenderer.FONT_HEIGHT, 0x000000, false);
            }
        }
    }

    private void renderInside(int mouseX, int mouseY, int left, int top, int right, int bottom) {
        GuiBetterAdvancementTab guiBetterAdvancementTab = this.selectedTab;
        int boxLeft = left + PADDING;
        int boxTop = top + 2*PADDING;
        int boxRight = right - PADDING;
        int boxBottom = bottom - PADDING;

        int width = boxRight - boxLeft;
        int height = boxBottom - boxTop;

        if (guiBetterAdvancementTab == null) {
            drawRect(boxLeft, boxTop, boxRight, boxBottom, -16777216);
            String s = I18n.format("advancements.empty");
            int i = this.fontRenderer.getStringWidth(s);
            this.fontRenderer.drawString(s, boxLeft + (width - i) / 2, boxTop + height / 2 - this.fontRenderer.FONT_HEIGHT, -1);
            this.fontRenderer.drawString(":(", boxLeft + (width - this.fontRenderer.getStringWidth(":(")) / 2, boxTop + height / 2 + this.fontRenderer.FONT_HEIGHT, -1);
        } else {
            GlStateManager.pushMatrix();
            GlStateManager.translate((float) (boxLeft), (float) (boxTop), -400.0F);
            GlStateManager.enableDepth();
            guiBetterAdvancementTab.drawContents(width, height);
            GlStateManager.popMatrix();
            GlStateManager.depthFunc(515);
            GlStateManager.disableDepth();
        }
    }

    public void renderWindow(int left, int top, int right, int bottom) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        RenderHelper.disableStandardItemLighting();
        this.mc.getTextureManager().bindTexture(this.selectedTab != null && this.selectedTab.isComplete()
            ? Resources.Gui.WINDOW_COMPLETED : Resources.Gui.WINDOW);
        // Top left corner
        this.drawTexturedModalRect(left, top, 0, 0, CORNER_SIZE, CORNER_SIZE);
        // Top side
        RenderUtil.renderRepeating(this, left + CORNER_SIZE, top, right - left - 2 * CORNER_SIZE, CORNER_SIZE, CORNER_SIZE, 0, WIDTH - 2 * CORNER_SIZE, CORNER_SIZE);
        // Top right corner
        this.drawTexturedModalRect(right - CORNER_SIZE, top, WIDTH - CORNER_SIZE, 0, CORNER_SIZE, CORNER_SIZE);
        // Left side
        RenderUtil.renderRepeating(this, left, top + CORNER_SIZE, CORNER_SIZE, bottom - top - 2 * CORNER_SIZE, 0, CORNER_SIZE, CORNER_SIZE, HEIGHT - CORNER_SIZE - CORNER_SIZE);
        // Right side
        RenderUtil.renderRepeating(this, right - CORNER_SIZE, top + CORNER_SIZE, CORNER_SIZE, bottom - top - 2 * CORNER_SIZE, WIDTH - CORNER_SIZE, CORNER_SIZE, CORNER_SIZE, HEIGHT - CORNER_SIZE - CORNER_SIZE);
        // Bottom left corner
        this.drawTexturedModalRect(left, bottom - CORNER_SIZE, 0, HEIGHT - CORNER_SIZE, CORNER_SIZE, CORNER_SIZE);
        // Bottom side
        RenderUtil.renderRepeating(this, left + CORNER_SIZE, bottom - CORNER_SIZE, right - left - 2 * CORNER_SIZE, CORNER_SIZE, CORNER_SIZE, HEIGHT - CORNER_SIZE, WIDTH - 2 * CORNER_SIZE, CORNER_SIZE);
        // Bottom right corner
        this.drawTexturedModalRect(right - CORNER_SIZE, bottom - CORNER_SIZE, WIDTH - CORNER_SIZE, HEIGHT - CORNER_SIZE, CORNER_SIZE, CORNER_SIZE);


        if (this.tabs.size() > 1) {
            int width = right - left;
            int height = bottom - top;
            layoutTabs(width);

            for (GuiBetterAdvancementTab tab : this.tabs.values()) {
                tab.drawTab(left, top, width, height, tab == this.selectedTab);
            }

            GlStateManager.enableRescaleNormal();
            GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            RenderHelper.enableGUIStandardItemLighting();
            GlStateManager.enableDepth();

            for (GuiBetterAdvancementTab tab : this.tabs.values()) {
                tab.drawIcon(left, top, width, height, this.itemRender);
            }
            GlStateManager.disableDepth();
            RenderHelper.disableStandardItemLighting();

            drawPageArrows(left, top, right, bottom);

            GlStateManager.disableBlend();
        }

        String windowTitle = selectedTab == null ? I18n.format("gui.advancements") : selectedTab.getTitle();
        int titleWidth = right - left - 16;
        if (selectedTab != null) {
            String count = selectedTab.getCompletedCount() + "/" + selectedTab.getTotalCount();
            titleWidth -= this.fontRenderer.getStringWidth(count) + 6;
            this.fontRenderer.drawString(count, right - 8 - this.fontRenderer.getStringWidth(count), top + 6, 4210752);
            drawShortcuts(left, top, right, bottom);
        }
        this.fontRenderer.drawString(this.fontRenderer.trimStringToWidth(windowTitle, Math.max(0, titleWidth)),
            left + 8, top + 6, 4210752);
    }

    private void renderToolTips(int mouseX, int mouseY, int left, int top, int right, int bottom) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        if (this.selectedTab != null) {
            GlStateManager.pushMatrix();
            GlStateManager.enableDepth();
            GlStateManager.translate((float) (left + PADDING), (float) (top + 2*PADDING), 400.0F);
            this.selectedTab.drawToolTips(mouseX - left - PADDING, mouseY - top - 2*PADDING, left, top, right - left - 2*PADDING, bottom - top - 3*PADDING);
            GlStateManager.disableDepth();
            GlStateManager.popMatrix();
        }

        int width = right - left;
        int height = bottom - top;

        if (this.tabs.size() > 1) {
            for (GuiBetterAdvancementTab tab : this.tabs.values()) {
                if (tab.isMouseOver(left, top, width, height, mouseX, mouseY)) {
                    drawLogicalHoveringText(Arrays.asList(tab.getTitle()), mouseX, mouseY);
                }
            }
        }

        GuiBetterAdvancement shortcut = findShortcut(mouseX, mouseY, left, top, right, bottom);
        if (shortcut != null) {
            drawLogicalHoveringText(Arrays.asList("§b" + shortcut.getTitle(), shortcut.getDescriptionText(),
                "§o" + I18n.format("betteradvancements.click_to_locate")), mouseX, mouseY);
        }
    }

    private void drawLogicalHoveringText(List<String> lines, int mouseX, int mouseY) {
        GuiUtils.drawHoveringText(lines, mouseX, mouseY,
            this.logicalWidth, this.logicalHeight, -1, this.fontRenderer);
    }

    public void rootAdvancementAdded(@Nonnull Advancement advancement) {
        GuiBetterAdvancementTab guiBetterAdvancementTab = GuiBetterAdvancementTab.create(
            this.mc, this, this.tabs.size(), advancement, this.windowWidth, this.windowHeight);

        if (guiBetterAdvancementTab != null) {
            this.tabs.put(advancement, guiBetterAdvancementTab);
        }
    }

    public void rootAdvancementRemoved(@Nonnull Advancement advancementIn) {
    }

    public void nonRootAdvancementAdded(@Nonnull Advancement advancementIn) {
        GuiBetterAdvancementTab guiBetterAdvancementTab = this.getTab(advancementIn);

        if (guiBetterAdvancementTab != null) {
            guiBetterAdvancementTab.addAdvancement(advancementIn);
        }
    }

    public void nonRootAdvancementRemoved(@Nonnull Advancement advancementIn) {
    }

    public void onUpdateAdvancementProgress(@Nonnull Advancement advancement, @Nonnull AdvancementProgress advancementProgress) {
        GuiBetterAdvancement guiBetterAdvancement = this.getAdvancementGui(advancement);

        if (guiBetterAdvancement != null) {
            guiBetterAdvancement.getAdvancementProgress(advancementProgress);
        }
    }

    public void setSelectedTab(@Nullable Advancement advancement) {
        this.selectedTab = this.tabs.get(advancement);
    }

    public void advancementsCleared() {
        this.tabs.clear();
        this.selectedTab = null;
    }

    @Nullable
    public GuiBetterAdvancement getAdvancementGui(Advancement advancement) {
        GuiBetterAdvancementTab guiBetterAdvancementTab = this.getTab(advancement);
        return guiBetterAdvancementTab == null ? null : guiBetterAdvancementTab.getAdvancementGui(advancement);
    }

    @Nullable
    private GuiBetterAdvancementTab getTab(@Nonnull Advancement advancement) {
        while (advancement.getParent() != null) {
            advancement = advancement.getParent();
        }

        return this.tabs.get(advancement);
    }

    private void layoutTabs(int width) {
        List<GuiBetterAdvancementTab> incomplete = new ArrayList<>();
        List<GuiBetterAdvancementTab> complete = new ArrayList<>();
        for (GuiBetterAdvancementTab tab : this.tabs.values()) {
            (tab.isComplete() ? complete : incomplete).add(tab);
            tab.setTabLayout(BetterAdvancementTabType.ABOVE, 0, false, false, false);
        }
        int perPage = tabsPerPage(width);
        incompletePage = Math.min(incompletePage, Math.max(0, (incomplete.size() - 1) / perPage));
        completePage = Math.min(completePage, Math.max(0, (complete.size() - 1) / perPage));
        layoutTabPage(incomplete, BetterAdvancementTabType.ABOVE, incompletePage, perPage);
        layoutTabPage(complete, BetterAdvancementTabType.BELOW, completePage, perPage);
    }

    private void layoutTabPage(List<GuiBetterAdvancementTab> tabs, BetterAdvancementTabType type, int page, int perPage) {
        int from = page * perPage;
        int to = Math.min(tabs.size(), from + perPage);
        for (int i = from; i < to; i++) {
            int slot = i - from;
            tabs.get(i).setTabLayout(type, slot, true, slot == 0, slot == perPage - 1);
        }
    }

    private int pageCount(boolean completed, int width) {
        int count = 0;
        for (GuiBetterAdvancementTab tab : this.tabs.values()) if (tab.isComplete() == completed) count++;
        int perPage = tabsPerPage(width);
        return Math.max(1, (count + perPage - 1) / perPage);
    }

    private int tabsPerPage(int width) {
        return Math.max(1, (width - BetterAdvancementTabType.WIDTH) / 31 + 1);
    }

    private void drawPageArrows(int left, int top, int right, int bottom) {
        int width = right - left;
        if (pageCount(false, width) > 1) {
            drawSprite(Resources.Gui.BUTTON_L, left - 16, top + TOP_PAGE_ARROW_Y, 12, 12);
            drawSprite(Resources.Gui.BUTTON_R, right + 4, top + TOP_PAGE_ARROW_Y, 12, 12);
        }
        if (pageCount(true, width) > 1) {
            drawSprite(Resources.Gui.BUTTON_L_COMPLETED, left - 16, bottom + BOTTOM_PAGE_ARROW_Y, 12, 12);
            drawSprite(Resources.Gui.BUTTON_R_COMPLETED, right + 4, bottom + BOTTOM_PAGE_ARROW_Y, 12, 12);
        }
    }

    private boolean handlePageArrowClick(int mouseX, int mouseY, int left, int top, int right, int bottom) {
        int width = right - left;
        int incompletePages = pageCount(false, width);
        int completePages = pageCount(true, width);
        if (incompletePages > 1 && mouseY >= top + TOP_PAGE_ARROW_Y && mouseY < top + TOP_PAGE_ARROW_Y + 12) {
            if (mouseX >= left - 16 && mouseX < left - 4) incompletePage = (incompletePage + incompletePages - 1) % incompletePages;
            else if (mouseX >= right + 4 && mouseX < right + 16) incompletePage = (incompletePage + 1) % incompletePages;
            else return false;
            return true;
        }
        if (completePages > 1 && mouseY >= bottom + BOTTOM_PAGE_ARROW_Y && mouseY < bottom + BOTTOM_PAGE_ARROW_Y + 12) {
            if (mouseX >= left - 16 && mouseX < left - 4) completePage = (completePage + completePages - 1) % completePages;
            else if (mouseX >= right + 4 && mouseX < right + 16) completePage = (completePage + 1) % completePages;
            else return false;
            return true;
        }
        return false;
    }

    private int shortcutCapacity(int entryCount, int top, int bottom) {
        int availableHeight = bottom - top - SHORTCUT_TOP_OFFSET;
        int withoutBadge = availableHeight < SHORTCUT_HEIGHT ? 0
            : 1 + (availableHeight - SHORTCUT_HEIGHT) / SHORTCUT_STRIDE;
        if (entryCount <= withoutBadge) return entryCount;
        int withBadge = (availableHeight - SHORTCUT_BADGE_HEIGHT) / SHORTCUT_STRIDE;
        return Math.max(0, Math.min(entryCount, withBadge));
    }

    private void drawShortcuts(int left, int top, int right, int bottom) {
        List<GuiBetterAdvancement> incomplete = selectedTab.getVisibleAdvancements(false);
        List<GuiBetterAdvancement> complete = selectedTab.getVisibleAdvancements(true);
        int incompleteCapacity = shortcutCapacity(incomplete.size(), top, bottom);
        int completeCapacity = shortcutCapacity(complete.size(), top, bottom);
        GlStateManager.enableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
            GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        drawShortcutColumn(incomplete, false, leftShortcutX(left), top + SHORTCUT_TOP_OFFSET, incompleteCapacity);
        drawShortcutColumn(complete, true, rightShortcutX(right), top + SHORTCUT_TOP_OFFSET, completeCapacity);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void drawShortcutColumn(List<GuiBetterAdvancement> entries, boolean completed,
                                    int x, int y, int capacity) {
        int shown = Math.min(entries.size(), capacity);
        for (int i = 0; i < shown; i++) {
            int iconX = x + (completed ? 4 : 6);
            int iconY = y + 6 + i * SHORTCUT_STRIDE;
            GuiBetterAdvancement entry = entries.get(i);
            drawSprite(Resources.Gui.side(completed, entry.getFrame()), x,
                y + i * SHORTCUT_STRIDE, 18, SHORTCUT_HEIGHT);
            GlStateManager.enableDepth();
            RenderHelper.enableGUIStandardItemLighting();
            GlStateManager.pushMatrix();
            GlStateManager.translate(iconX, iconY, 0.0F);
            GlStateManager.scale(0.5F, 0.5F, 0.5F);
            this.itemRender.renderItemAndEffectIntoGUI(null, entry.getIcon(), 0, 0);
            GlStateManager.popMatrix();
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /** Draw overflow badges before the window, so their inner ends sit underneath its frame. */
    private void drawShortcutBadges(int left, int top, int right, int bottom) {
        if (this.selectedTab == null) return;
        List<GuiBetterAdvancement> incomplete = this.selectedTab.getVisibleAdvancements(false);
        List<GuiBetterAdvancement> complete = this.selectedTab.getVisibleAdvancements(true);
        int incompleteCapacity = shortcutCapacity(incomplete.size(), top, bottom);
        int completeCapacity = shortcutCapacity(complete.size(), top, bottom);
        GlStateManager.enableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
            GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        drawShortcutBadge(incomplete, false, left,
            top + SHORTCUT_TOP_OFFSET, incompleteCapacity);
        drawShortcutBadge(complete, true, right,
            top + SHORTCUT_TOP_OFFSET, completeCapacity);
        GlStateManager.disableBlend();
    }

    private void drawShortcutBadge(List<GuiBetterAdvancement> entries, boolean rightSide,
                                   int windowEdge, int y, int capacity) {
        int shown = Math.min(entries.size(), capacity);
        int remaining = entries.size() - shown;
        if (remaining <= 0) return;

        String text = "+" + remaining;
        int textWidth = this.fontRenderer.getStringWidth(text);
        // Keep the plate tucked farther beneath the window.  Crop the texture itself
        // instead of relying on the window's partly transparent border to hide it.
        int desiredVisibleWidth = Math.min(SIDE, textWidth + 7);
        int availableWidth = rightSide ? this.logicalWidth - windowEdge : windowEdge;
        int visibleWidth = Math.max(0, Math.min(desiredVisibleWidth, availableWidth));
        if (visibleWidth == 0) return;
        int badgeY = y + shown * SHORTCUT_STRIDE;
        int badgeX = rightSide ? windowEdge : windowEdge - visibleWidth;
        int textureX = rightSide ? SIDE - visibleWidth : 0;
        int spare = Math.max(0, visibleWidth - textWidth);
        // Mirror the asymmetric pixel: one extra outer pixel on each side.
        int textX = badgeX + (rightSide ? spare / 2 : (spare + 1) / 2);

        drawSpritePart(Resources.Gui.SIDES, badgeX, badgeY, textureX, visibleWidth,
            SHORTCUT_BADGE_HEIGHT, SIDE, SHORTCUT_BADGE_HEIGHT);
        this.fontRenderer.drawString(text, Math.max(0, textX), badgeY + 4, 0xFFFFFF);
    }

    @Nullable
    private GuiBetterAdvancement findShortcut(int mouseX, int mouseY, int left, int top, int right, int bottom) {
        if (selectedTab == null) return null;
        List<GuiBetterAdvancement> incomplete = selectedTab.getVisibleAdvancements(false);
        List<GuiBetterAdvancement> complete = selectedTab.getVisibleAdvancements(true);
        int incompleteCapacity = shortcutCapacity(incomplete.size(), top, bottom);
        int completeCapacity = shortcutCapacity(complete.size(), top, bottom);
        GuiBetterAdvancement found = findShortcutInColumn(incomplete, mouseX, mouseY,
            leftShortcutX(left), top + SHORTCUT_TOP_OFFSET, incompleteCapacity);
        return found != null ? found : findShortcutInColumn(complete, mouseX, mouseY,
            rightShortcutX(right), top + SHORTCUT_TOP_OFFSET, completeCapacity);
    }

    @Nullable
    private GuiBetterAdvancement findShortcutInColumn(List<GuiBetterAdvancement> entries, int mouseX, int mouseY,
                                                       int x, int y, int capacity) {
        int shown = Math.min(entries.size(), capacity);
        if (mouseX < x || mouseX >= x + 18 || mouseY < y) return null;
        int index = (mouseY - y) / SHORTCUT_STRIDE;
        return index >= 0 && index < shown
            && mouseY - y - index * SHORTCUT_STRIDE < SHORTCUT_HEIGHT ? entries.get(index) : null;
    }

    private int leftShortcutX(int left) {
        return Math.max(0, left - 18);
    }

    private int rightShortcutX(int right) {
        return Math.min(this.logicalWidth - 18, right);
    }

    private void drawSprite(ResourceLocation texture, int x, int y, int width, int height) {
        this.mc.getTextureManager().bindTexture(texture);
        this.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, width, height, width, height);
    }

    private void drawSpritePart(ResourceLocation texture, int x, int y, int textureX,
                                int width, int height, int textureWidth, int textureHeight) {
        this.mc.getTextureManager().bindTexture(texture);
        this.drawModalRectWithCustomSizedTexture(x, y, textureX, 0.0F,
            width, height, textureWidth, textureHeight);
    }
}
