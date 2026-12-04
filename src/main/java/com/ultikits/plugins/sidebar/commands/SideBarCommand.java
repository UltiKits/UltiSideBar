package com.ultikits.plugins.sidebar.commands;

import com.ultikits.plugins.sidebar.service.SideBarService;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.abstracts.command.BaseCommandExecutor;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import com.ultikits.ultitools.text.Messages;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Sidebar toggle command.
 *
 * @author wisdomme
 * @version 1.0.0
 */
@CmdTarget(CmdTarget.CmdTargetType.BOTH)
@CmdExecutor(
    alias = {"sidebar", "sb"},
    permission = "ultisidebar.toggle",
    description = "sidebar.command.description"
)
public class SideBarCommand extends BaseCommandExecutor {
    
    @Autowired
    private UltiToolsPlugin plugin;

    @Autowired
    private Messages messages;

    @Autowired
    private SideBarService sideBarService;
    
    @CmdMapping(format = "toggle")
    @CmdTarget(CmdTarget.CmdTargetType.PLAYER)
    public void toggle(@CmdSender Player player) {
        boolean enabled = sideBarService.toggleSidebar(player);
        if (enabled) {
            sendOnReply(player);
        } else {
            messages.send(player, messages.key("sidebar.toggle.off"));
        }
    }
    
    @CmdMapping(format = "on")
    @CmdTarget(CmdTarget.CmdTargetType.PLAYER)
    public void on(@CmdSender Player player) {
        sideBarService.enableSidebar(player);
        sendOnReply(player);
    }

    /**
     * Confirms that the sidebar is on, or says that it is on but another scoreboard keeps the slot
     * for now (UltiKits/UltiSideBar#26).
     */
    private void sendOnReply(Player player) {
        if (sideBarService.isSlotTakenByAnother(player)) {
            messages.send(player, messages.key("sidebar.toggle.on_occupied"));
        } else {
            messages.send(player, messages.key("sidebar.toggle.on"));
        }
    }
    
    @CmdMapping(format = "off")
    @CmdTarget(CmdTarget.CmdTargetType.PLAYER)
    public void off(@CmdSender Player player) {
        sideBarService.disableSidebar(player);
        messages.send(player, messages.key("sidebar.toggle.off"));
    }
    
    @CmdMapping(format = "reload", permission = "ultisidebar.admin")
    public void reload(@CmdSender CommandSender sender) {
        plugin.reloadSelf();
        messages.send(sender, messages.key("sidebar.lifecycle.reloaded"));
    }
    
    @CmdMapping(format = "")
    public void help(@CmdSender CommandSender sender) {
        messages.send(sender, messages.key("sidebar.help.title"));
        messages.send(sender, messages.key("sidebar.help.toggle"));
        messages.send(sender, messages.key("sidebar.help.on"));
        messages.send(sender, messages.key("sidebar.help.off"));
        if (sender.hasPermission("ultisidebar.admin")) {
            messages.send(sender, messages.key("sidebar.help.reload"));
        }
    }
    
    @Override
    protected void handleHelp(CommandSender sender) {
        help(sender);
    }
}
