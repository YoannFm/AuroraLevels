package gg.auroramc.levels.api.data;

import gg.auroramc.levels.leveler.LevelProfiles;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class LevelDataTest {
    private final UUID player = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();
    private UUID playing = player;
    private UUID deleted;

    private LevelData load(YamlConfiguration yaml) {
        LevelProfiles.set(new LevelProfiles() {
            @Override
            public UUID current(UUID id) {
                return playing;
            }

            @Override
            public boolean isDeleted(UUID id) {
                return id.equals(deleted);
            }
        });
        var data = new LevelData();
        data.setUuid(player);
        data.initFrom(yaml);
        return data;
    }

    @AfterEach
    void reset() {
        LevelProfiles.set(new LevelProfiles());
    }

    @Test
    void profilesHaveTheirOwnLevelAndSurviveASave() {
        var old = new YamlConfiguration();
        old.set("level", 12);
        old.set("currentXP", 34.5);
        var data = load(old);
        assertEquals(12, data.getLevel(), "level from before NovaProfil");

        playing = second;
        assertEquals(0, data.getLevel());
        data.setLevel(3);
        data.setCurrentXP(7);
        data.serializeInto(old);
        assertEquals(12, old.getInt("level"));

        var again = load(old);
        assertEquals(3, again.getLevel());
        assertEquals(7, again.getCurrentXP());
        playing = player;
        assertEquals(12, again.getLevel());
        assertEquals(34.5, again.getCurrentXP());
        assertEquals(12, again.getHighestLevel());
    }

    @Test
    void permissionsGivenByLevelsAreRemembered() {
        var yaml = new YamlConfiguration();
        assertNull(load(yaml).getGivenPermissions(), "not looked up yet");

        var data = load(yaml);
        data.setGivenPermissions(List.of());
        data.serializeInto(yaml);
        assertEquals(Set.of(), load(yaml).getGivenPermissions());

        data.setPermissionGiven("fly", true);
        data.setPermissionGiven("home.2 world=nether", true);
        data.setPermissionGiven("fly", false);
        data.serializeInto(yaml);
        assertEquals(Set.of("home.2 world=nether"), load(yaml).getGivenPermissions());
    }

    @Test
    void leaderboardUsesTheBestProfileThatStillExists() {
        var data = load(new YamlConfiguration());
        data.setLevel(5);
        playing = second;
        data.setLevel(9);
        assertEquals(9, data.getBest((level, xp) -> level));
        deleted = second;
        assertEquals(5, data.getBest((level, xp) -> level));
    }
}
