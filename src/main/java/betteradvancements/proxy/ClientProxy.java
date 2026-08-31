package betteradvancements.proxy;

import betteradvancements.advancements.CriterionDesc;
import betteradvancements.config.ConfigHandler;
import betteradvancements.handler.GuiOpenHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import betteradvancements.entity.EntityAdvancementFrame;
import betteradvancements.gui.GuiScreenBetterAdvancements;
import betteradvancements.render.RenderAdvancementFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.registry.RenderingRegistry;

@SuppressWarnings("unused")
public class ClientProxy extends CommonProxy {
    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        ConfigHandler.init(event.getModConfigurationDirectory());
        CriterionDesc.getLoadedModIds();
        MinecraftForge.EVENT_BUS.register(new GuiOpenHandler());
        MinecraftForge.EVENT_BUS.register(new ConfigHandler());
        RenderingRegistry.registerEntityRenderingHandler(EntityAdvancementFrame.class,
            manager -> new RenderAdvancementFrame(manager, Minecraft.getMinecraft().getRenderItem()));
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        CriterionDesc.loadJson();
    }

    @Override
    public void openAdvancement(ResourceLocation advancement) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null && mc.player.connection != null) {
            mc.displayGuiScreen(new GuiScreenBetterAdvancements(mc.player.connection.getAdvancementManager(), advancement));
        }
    }
}
