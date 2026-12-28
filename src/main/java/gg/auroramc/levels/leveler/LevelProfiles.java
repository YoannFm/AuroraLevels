package gg.auroramc.levels.leveler;

import java.util.UUID;

/**
 * Which of a player's levels is used. Without NovaProfil (see NovaProfilHook) they only have one, under their uuid.
 */
public class LevelProfiles {
    private static volatile LevelProfiles instance = new LevelProfiles();

    public static LevelProfiles get() {
        return instance;
    }

    public static void set(LevelProfiles profiles) {
        instance = profiles;
    }

    /**
     * The profile the player plays, or the last one if they are offline or choosing one.
     */
    public UUID current(UUID player) {
        return player;
    }

    /**
     * False while an online player has no profile loaded, their level mustn't change then.
     */
    public boolean isPlaying(UUID player) {
        return true;
    }

    public boolean isDeleted(UUID profile) {
        return false;
    }
}
