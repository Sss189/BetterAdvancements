package betteradvancements.client;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancementManager;

import javax.annotation.Nullable;

/**
 * Reads advancement state from this physical client's own server-synchronized progress map.
 * No resolved silver/gold state is stored on the shared entity, so dynamic frames may render
 * differently for different players looking at the same entity.
 */
public final class ClientAdvancementState {
    private ClientAdvancementState() {}

    public static boolean isCompleted(@Nullable Advancement advancement) {
        Minecraft mc = Minecraft.getMinecraft();
        if (advancement == null || mc.player == null || mc.player.connection == null) return false;

        ClientAdvancementManager manager = mc.player.connection.getAdvancementManager();
        AdvancementProgress progress = manager.advancementToProgress.get(advancement);
        return progress != null && progress.isDone();
    }
}
