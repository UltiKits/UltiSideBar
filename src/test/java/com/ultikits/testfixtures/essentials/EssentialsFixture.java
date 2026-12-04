package com.ultikits.testfixtures.essentials;

import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public final class EssentialsFixture extends UltiToolsPlugin {
    public EssentialsFixture(Path folder, boolean enabled) throws IOException {
        super("UltiEssentials", "1.0.0", List.of(), List.of(), 710, EssentialsFixture.class.getName(), folder.toString());
        var config = new YamlConfiguration();
        config.set("features.scoreboard.enabled", enabled);
        config.save(folder.resolve("config/essentials.yml").toFile());
    }

    @Override
    public boolean registerSelf() {
        return true;
    }
}
