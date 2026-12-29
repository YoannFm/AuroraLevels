package gg.auroramc.levels.api.data;

import com.google.common.util.concurrent.AtomicDouble;
import gg.auroramc.aurora.api.user.UserDataHolder;
import gg.auroramc.aurora.api.util.NamespacedId;
import gg.auroramc.levels.leveler.LevelProfiles;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.ToDoubleBiFunction;

/**
 * A player's level. With NovaProfil they have one for each profile, and this reads and changes the one they play.
 */
public class LevelData extends UserDataHolder {
    private static final class Progress {
        private final AtomicInteger level = new AtomicInteger(0);
        private final AtomicDouble currentXP = new AtomicDouble(0);

        private void saveTo(ConfigurationSection data) {
            data.set("level", level.get());
            data.set("currentXP", currentXP.get());
        }

        private static Progress from(ConfigurationSection data) {
            var progress = new Progress();
            progress.level.set(data.getInt("level", 0));
            progress.currentXP.set(data.getDouble("currentXP", 0));
            return progress;
        }
    }

    // By profile. The one with the player's uuid is their only one without NovaProfil, and the first profile of those
    // who played before it was installed.
    private final Map<UUID, Progress> profiles = new ConcurrentHashMap<>();

    // The player's permissions that come from a level and not from an admin, null until they are first looked up
    private volatile Set<String> givenPermissions;

    private Progress current() {
        return profiles.computeIfAbsent(LevelProfiles.get().current(getUniqueId()), id -> new Progress());
    }

    // Overrides a method that only the Aurora made for NovaProfil has: it then leaves the profiles in here alone
    public boolean isProfileAware() {
        return true;
    }

    @Override
    public NamespacedId getId() {
        return NamespacedId.fromDefault("level");
    }

    @Override
    public void serializeInto(ConfigurationSection data) {
        profiles.getOrDefault(getUniqueId(), new Progress()).saveTo(data);
        var given = givenPermissions;
        data.set("givenPermissions", given != null ? given.stream().sorted().toList() : null);
        data.set("profiles", null);
        for (var entry : profiles.entrySet()) {
            var progress = entry.getValue();
            if (entry.getKey().equals(getUniqueId()) || progress.level.get() == 0 && progress.currentXP.get() == 0) continue;
            progress.saveTo(data.createSection("profiles." + entry.getKey()));
        }
    }

    @Override
    public void initFrom(ConfigurationSection data) {
        if (data == null) return;
        profiles.put(getUniqueId(), Progress.from(data));
        if (data.isList("givenPermissions")) {
            givenPermissions = ConcurrentHashMap.newKeySet();
            givenPermissions.addAll(data.getStringList("givenPermissions"));
        }
        var others = data.getConfigurationSection("profiles");
        if (others == null) return;
        for (var id : others.getKeys(false)) {
            profiles.put(UUID.fromString(id), Progress.from(others.getConfigurationSection(id)));
        }
    }

    public int getLevel() {
        return current().level.get();
    }

    public double getCurrentXP() {
        return current().currentXP.get();
    }

    public void setLevel(int level) {
        current().level.set(level);
        dirty.set(true);
    }

    public void setCurrentXP(double currentXP) {
        current().currentXP.set(currentXP);
        dirty.set(true);
    }

    public @Nullable Set<String> getGivenPermissions() {
        var given = givenPermissions;
        return given != null ? Set.copyOf(given) : null;
    }

    public void setGivenPermissions(Collection<String> permissions) {
        Set<String> given = ConcurrentHashMap.newKeySet();
        given.addAll(permissions);
        givenPermissions = given;
        dirty.set(true);
    }

    public void setPermissionGiven(String permission, boolean isGiven) {
        if (isGiven ? givenPermissions.add(permission) : givenPermissions.remove(permission)) dirty.set(true);
    }

    /**
     * The highest level of all their profiles, also deleted ones.
     */
    public int getHighestLevel() {
        return profiles.values().stream().mapToInt(progress -> progress.level.get()).max().orElse(0);
    }

    /**
     * The value of one profile.
     *
     * @param value of a level and its current xp
     */
    public double getValue(UUID profile, ToDoubleBiFunction<Integer, Double> value) {
        var progress = profiles.get(profile);
        return progress == null ? 0 : value.applyAsDouble(progress.level.get(), progress.currentXP.get());
    }

    /**
     * The value of their best profile, deleted ones don't count.
     *
     * @param value of a level and its current xp
     */
    public double getBest(ToDoubleBiFunction<Integer, Double> value) {
        return profiles.entrySet().stream()
                .filter(entry -> !LevelProfiles.get().isDeleted(entry.getKey()))
                .mapToDouble(entry -> value.applyAsDouble(entry.getValue().level.get(), entry.getValue().currentXP.get()))
                .max().orElse(0);
    }
}
