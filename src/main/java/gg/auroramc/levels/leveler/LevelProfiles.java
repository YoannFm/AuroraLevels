package gg.auroramc.levels.leveler;

import gg.auroramc.aurora.api.user.AuroraUser;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Which of a player's levels is used. Without NovaProfil (see NovaProfilHook) they only have one, under their uuid.
 */
public class LevelProfiles {
    private static volatile LevelProfiles instance = new LevelProfiles();
    // Only an Aurora that knows profiles has it
    private static final @Nullable Method USER_PROFILE = findUserProfile();

    public static LevelProfiles get() {
        return instance;
    }

    public static void set(LevelProfiles profiles) {
        instance = profiles;
    }

    private static @Nullable Method findUserProfile() {
        try {
            return AuroraUser.class.getMethod("getProfile");
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    /**
     * The profile whose leaderboard entry the user has, null if they have one entry for all their profiles.
     */
    public static @Nullable UUID ofUser(AuroraUser user) {
        if (USER_PROFILE == null || !instance.isSeparated()) return null;
        try {
            return (UUID) USER_PROFILE.invoke(user);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    protected boolean isSeparated() {
        return false;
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
