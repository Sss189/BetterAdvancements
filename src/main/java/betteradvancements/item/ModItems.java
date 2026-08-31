package betteradvancements.item;

import betteradvancements.reference.Reference;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraft.client.renderer.block.model.ModelBakery;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = Reference.ID)
public final class ModItems {
    public static final ItemAdvancementFrame ADVANCEMENT_FRAME = new ItemAdvancementFrame();

    private ModItems() {}

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(ADVANCEMENT_FRAME);
    }

    @Mod.EventBusSubscriber(modid = Reference.ID, value = Side.CLIENT)
    public static final class Models {
        @SubscribeEvent
        public static void registerModels(ModelRegistryEvent event) {
            ModelBakery.registerItemVariants(ADVANCEMENT_FRAME,
                new ResourceLocation(Reference.ID, "advancement_frame_silver"),
                new ResourceLocation(Reference.ID, "advancement_frame_gold"),
                new ResourceLocation(Reference.ID, "advancement_frame_completed"),
                new ResourceLocation(Reference.ID, "advancement_frame_dynamic"));
            ModelLoader.setCustomModelResourceLocation(ADVANCEMENT_FRAME, 0,
                new ModelResourceLocation(Reference.ID + ":advancement_frame", "inventory"));
        }
    }
}
