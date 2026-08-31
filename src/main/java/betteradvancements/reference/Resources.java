package betteradvancements.reference;

import net.minecraft.advancements.FrameType;
import net.minecraft.util.ResourceLocation;

public final class Resources {
    private static ResourceLocation resourceLocation(String location) {
        return new ResourceLocation(Reference.ID, location);
    }

    public static final class Gui {
        public static final ResourceLocation WINDOW = resourceLocation(Textures.Gui.WINDOW);
        public static final ResourceLocation WINDOW_COMPLETED = resourceLocation(Textures.Gui.WINDOW_COMPLETED);
        public static final ResourceLocation TABS = resourceLocation(Textures.Gui.TABS);
        public static final ResourceLocation TABS_L = resourceLocation(Textures.Gui.TABS_L);
        public static final ResourceLocation TABS_M = resourceLocation(Textures.Gui.TABS_M);
        public static final ResourceLocation TABS_R = resourceLocation(Textures.Gui.TABS_R);
        public static final ResourceLocation TABS_L_SELECTED = resourceLocation(Textures.Gui.TABS_L_SELECTED);
        public static final ResourceLocation TABS_M_SELECTED = resourceLocation(Textures.Gui.TABS_M_SELECTED);
        public static final ResourceLocation TABS_R_SELECTED = resourceLocation(Textures.Gui.TABS_R_SELECTED);
        public static final ResourceLocation TABS_L_COMPLETED = resourceLocation(Textures.Gui.TABS_L_COMPLETED);
        public static final ResourceLocation TABS_M_COMPLETED = resourceLocation(Textures.Gui.TABS_M_COMPLETED);
        public static final ResourceLocation TABS_R_COMPLETED = resourceLocation(Textures.Gui.TABS_R_COMPLETED);
        public static final ResourceLocation TABS_L_SELECTED_COMPLETED = resourceLocation(Textures.Gui.TABS_L_SELECTED_COMPLETED);
        public static final ResourceLocation TABS_M_SELECTED_COMPLETED = resourceLocation(Textures.Gui.TABS_M_SELECTED_COMPLETED);
        public static final ResourceLocation TABS_R_SELECTED_COMPLETED = resourceLocation(Textures.Gui.TABS_R_SELECTED_COMPLETED);
        public static final ResourceLocation SIDES = resourceLocation(Textures.Gui.SIDES);
        public static final ResourceLocation SIDES_L = resourceLocation(Textures.Gui.SIDES_L);
        public static final ResourceLocation SIDES_R = resourceLocation(Textures.Gui.SIDES_R);
        public static final ResourceLocation SIDES_L_GOAL = resourceLocation(Textures.Gui.SIDES_L_GOAL);
        public static final ResourceLocation SIDES_R_GOAL = resourceLocation(Textures.Gui.SIDES_R_GOAL);
        public static final ResourceLocation SIDES_L_CHALLENGE = resourceLocation(Textures.Gui.SIDES_L_CHALLENGE);
        public static final ResourceLocation SIDES_R_CHALLENGE = resourceLocation(Textures.Gui.SIDES_R_CHALLENGE);
        public static final ResourceLocation BUTTON_L = resourceLocation(Textures.Gui.BUTTON_L);
        public static final ResourceLocation BUTTON_R = resourceLocation(Textures.Gui.BUTTON_R);
        public static final ResourceLocation BUTTON_L_COMPLETED = resourceLocation(Textures.Gui.BUTTON_L_COMPLETED);
        public static final ResourceLocation BUTTON_R_COMPLETED = resourceLocation(Textures.Gui.BUTTON_R_COMPLETED);
        public static final ResourceLocation WIDGETS = resourceLocation(Textures.Gui.WIDGETS);

        public static ResourceLocation tab(boolean completed, boolean selected, boolean first, boolean last) {
            if (completed) {
                if (selected) return first ? TABS_L_SELECTED_COMPLETED : last ? TABS_R_SELECTED_COMPLETED : TABS_M_SELECTED_COMPLETED;
                return first ? TABS_L_COMPLETED : last ? TABS_R_COMPLETED : TABS_M_COMPLETED;
            }
            if (selected) return first ? TABS_L_SELECTED : last ? TABS_R_SELECTED : TABS_M_SELECTED;
            return first ? TABS_L : last ? TABS_R : TABS_M;
        }

        public static ResourceLocation side(boolean completed, FrameType frame) {
            if (frame == FrameType.CHALLENGE) return completed ? SIDES_R_CHALLENGE : SIDES_L_CHALLENGE;
            if (frame == FrameType.GOAL) return completed ? SIDES_R_GOAL : SIDES_L_GOAL;
            return completed ? SIDES_R : SIDES_L;
        }
    }
}
