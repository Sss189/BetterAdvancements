package betteradvancements.render;

import betteradvancements.entity.EntityAdvancementFrame;
import betteradvancements.client.ClientAdvancementState;
import betteradvancements.reference.Reference;
import net.minecraft.advancements.Advancement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;

public class RenderAdvancementFrame extends Render<EntityAdvancementFrame> {
    private static final ModelResourceLocation SILVER = new ModelResourceLocation(Reference.ID + ":advancement_frame_silver", "inventory");
    private static final ModelResourceLocation GOLD = new ModelResourceLocation(Reference.ID + ":advancement_frame_gold", "inventory");
    private final Minecraft mc = Minecraft.getMinecraft();
    private final RenderItem itemRenderer;

    public RenderAdvancementFrame(RenderManager manager, RenderItem itemRenderer) {
        super(manager);
        this.itemRenderer = itemRenderer;
    }

    @Override
    public void doRender(EntityAdvancementFrame entity, double x, double y, double z, float yaw, float partialTicks) {
        Advancement advancement = findAdvancement(entity.getAdvancement());
        boolean gold = entity.getTexture() == 1
            || entity.getTexture() == 2 && ClientAdvancementState.isCompleted(advancement);

        GlStateManager.pushMatrix();
        BlockPos pos = entity.getHangingPosition();
        GlStateManager.translate(pos.getX() - entity.posX + x + 0.5D,
            pos.getY() - entity.posY + y + 0.5D, pos.getZ() - entity.posZ + z + 0.5D);
        GlStateManager.rotate(180.0F - entity.rotationYaw, 0.0F, 1.0F, 0.0F);
        this.renderManager.renderEngine.bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        BlockRendererDispatcher dispatcher = this.mc.getBlockRendererDispatcher();
        IBakedModel model = dispatcher.getBlockModelShapes().getModelManager().getModel(gold ? GOLD : SILVER);
        GlStateManager.pushMatrix();
        GlStateManager.translate(-0.5F, -0.5F, -0.5F);
        dispatcher.getBlockModelRenderer().renderModelBrightnessColor(model, 1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();

        if (advancement != null && advancement.getDisplay() != null) {
            ItemStack icon = advancement.getDisplay().getIcon();
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0F, 0.0F, 0.46875F);
            GlStateManager.scale(0.5F, 0.5F, 0.5F);
            GlStateManager.disableLighting();
            // Match vanilla RenderItemFrame: enchanted-item rendering changes the
            // individual OpenGL lights and blend/depth state, so isolate it here.
            GlStateManager.pushAttrib();
            RenderHelper.enableStandardItemLighting();
            this.itemRenderer.renderItem(icon, ItemCameraTransforms.TransformType.FIXED);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.popAttrib();
            GlStateManager.enableLighting();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();

        if (advancement != null && advancement.getDisplay() != null && this.renderManager.pointedEntity == entity) {
            double distance = entity.getDistanceSq(this.renderManager.renderViewEntity);
            if (distance < 4096.0D) {
                String color = gold ? "§6" : "§7";
                this.renderLivingLabel(entity, color + advancement.getDisplay().getTitle().getFormattedText(),
                    x + entity.facingDirection.getXOffset() * 0.3F, y - 0.25D,
                    z + entity.facingDirection.getZOffset() * 0.3F, 64);
            }
        }
    }

    @Nullable
    private Advancement findAdvancement(String id) {
        if (id == null || id.isEmpty() || mc.player == null || mc.player.connection == null) return null;
        try {
            return mc.player.connection.getAdvancementManager().getAdvancementList().getAdvancement(new ResourceLocation(id));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    @Nullable
    @Override
    protected ResourceLocation getEntityTexture(EntityAdvancementFrame entity) {
        return null;
    }
}
