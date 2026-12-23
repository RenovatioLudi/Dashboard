package gtnhqol.dashboard.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import gtnhqol.dashboard.client.gui.DashboardConfigScreen;

/** The config button in Mod Menu's list. Only loaded when Mod Menu asks for it. */
public final class ModMenuEntry implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return DashboardConfigScreen::new;
    }
}
