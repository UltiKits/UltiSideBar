package com.ultikits.plugins.sidebar;

import com.ultikits.plugins.sidebar.service.SideBarService;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.UltiToolsModule;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/**
 * UltiSideBar - Customizable sidebar scoreboard.
 * <p>
 * Features:
 * - Dynamic sidebar with PlaceholderAPI support
 * - Per-world configuration
 * - Toggle command with persistent preferences
 * - Auto-update with content caching
 * - Hot reload support
 * </p>
 *
 * @author wisdomme
 * @version 1.0.0
 */
@UltiToolsModule(scanBasePackages = {"com.ultikits.plugins.sidebar"})
public class UltiSideBar extends UltiToolsPlugin {

    @Autowired
    private Messages messages;

    @Override
    public boolean registerSelf() {
        SideBarService sideBarService = getBeanRegistry().getBean(SideBarService.class);
        if (sideBarService != null) {
            sideBarService.init();
            sideBarService.scheduleOtherSidebarNotice();
        }

        logLifecycle("sidebar.lifecycle.enabled");
        return true;
    }

    @Override
    protected void onUnregister() {
        SideBarService sideBarService = getBeanRegistry().getBean(SideBarService.class);
        if (sideBarService != null) {
            sideBarService.shutdown();
        }

        logLifecycle("sidebar.lifecycle.disabled");
    }

    /**
     * Refreshes the sidebar service after the framework's final {@code reloadSelf()} has already
     * reloaded this module's configuration, so this hook must not reload it again.
     */
    @Override
    protected void onReload() {
        SideBarService sideBarService = getBeanRegistry().getBean(SideBarService.class);
        if (sideBarService != null) {
            sideBarService.reload();
        }
        logLifecycle("sidebar.lifecycle.reloaded");
    }

    private void logLifecycle(String key) {
        getLogger().info(PlainTextComponentSerializer.plainText().serialize(messages.render(messages.key(key), Audience.empty())));
    }
}
