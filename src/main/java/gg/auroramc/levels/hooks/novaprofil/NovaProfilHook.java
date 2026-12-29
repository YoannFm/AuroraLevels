package gg.auroramc.levels.hooks.novaprofil;

import fr.novadev.novaprofil.api.ProfileAPI;
import fr.novadev.novaprofil.api.ProfileEvent;
import gg.auroramc.aurora.api.plugin.Hook;
import gg.auroramc.levels.AuroraLevels;
import gg.auroramc.levels.leveler.LevelProfiles;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.UUID;

/**
 * Every NovaProfil profile has its own level.
 */
public class NovaProfilHook implements Hook<AuroraLevels>, Listener {
    private AuroraLevels plugin;

    @Override
    public void hook(AuroraLevels plugin) {
        this.plugin = plugin;
        var api = Bukkit.getServicesManager().load(ProfileAPI.class);
        if (api == null) {
            // It can't reach its database, it refuses all players then
            AuroraLevels.logger().severe("NovaProfil didn't start, see its errors. Levels aren't separated by profile until the next restart!");
            return;
        }
        LevelProfiles.set(new Profiles(plugin, api));
        AuroraLevels.logger().info("Hooked into NovaProfil, every profile has its own level (level-per-profile in config.yml).");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onProfile(ProfileEvent event) {
        var player = Bukkit.getPlayer(event.getProfile().getAccount());
        if (player == null) return;
        switch (event.getType()) {
            case LOAD -> plugin.getLeveler().correctPlayer(player);
            case DELETE -> plugin.getLeveler().updateLeaderboard(player);
            default -> {
            }
        }
    }

    private static final class Profiles extends LevelProfiles {
        private final AuroraLevels plugin;
        private final ProfileAPI api;

        private Profiles(AuroraLevels plugin, ProfileAPI api) {
            this.plugin = plugin;
            this.api = api;
        }

        @Override
        protected boolean isSeparated() {
            return plugin.getConfigManager().getLevelConfig().getLevelPerProfile();
        }

        @Override
        public UUID current(UUID player) {
            if (!isSeparated()) return player;
            var profile = api.getActiveProfile(player);
            if (profile == null) profile = api.getSelectedProfile(player);
            return profile != null ? profile.getId() : player;
        }

        @Override
        public boolean isPlaying(UUID player) {
            return !isSeparated() || api.getActiveProfile(player) != null;
        }

        @Override
        public boolean isDeleted(UUID profileId) {
            var profile = isSeparated() ? api.getProfile(profileId) : null;
            return profile != null && !profile.isUsable();
        }
    }
}
