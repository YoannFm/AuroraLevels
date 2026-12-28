package gg.auroramc.levels.hooks.luckperms;

import gg.auroramc.aurora.api.reward.PermissionReward;
import gg.auroramc.aurora.api.reward.RewardCorrector;
import gg.auroramc.levels.AuroraLevels;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.node.Node;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class PermissionCorrector implements RewardCorrector {
    private AuroraLevels plugin;

    public PermissionCorrector(AuroraLevels plugin) {
        this.plugin = plugin;
    }

    @Override
    public void correctRewards(Player player) {
        var leveler = plugin.getLeveler();
        var data = leveler.getUserData(player);
        var level = data.getLevel();

        List<Node> nodesToAdd = new ArrayList<>();
        // Given by the levels of the player's other profiles, LuckPerms keeps permissions by player
        List<Node> nodesToRemove = new ArrayList<>();

        for (int i = 1; i <= Math.max(level, data.getHighestLevel()); i++) {
            var matcher = leveler.getLevelMatcher().getBestMatcher(i);
            if (matcher == null) continue;
            var formulaPlaceholders = leveler.getRewardFormulaPlaceholders(player, i);

            for (var reward : matcher.computeRewards(i)) {
                if (reward instanceof PermissionReward permissionReward) {
                    if (permissionReward.getPermissions() == null || permissionReward.getPermissions().isEmpty()) {
                        continue;
                    }

                    var nodes = permissionReward.buildNodes(player, formulaPlaceholders);
                    (i <= level ? nodesToAdd : nodesToRemove).addAll(nodes);
                }
            }
        }

        nodesToRemove.removeAll(nodesToAdd);

        var user = LuckPermsProvider.get().getUserManager().getUser(player.getUniqueId());
        if(user == null) {
            AuroraLevels.logger().severe("User " + player.getName() + " is not loaded in LuckPerms, failed to correct permission rewards!");
            return;
        }

        if (data.getGivenPermissions() == null) {
            // From before they were remembered: what a level gives comes from the level
            data.setGivenPermissions(Stream.concat(nodesToAdd.stream(), nodesToRemove.stream())
                    .filter(node -> LevelPermissionReward.isPresent(user, node)).map(LevelPermissionReward::id).toList());
        }
        var given = data.getGivenPermissions();

        int addedNodes = 0;

        for (var node : nodesToAdd) {
            if (!LevelPermissionReward.isPresent(user, node)) {
                AuroraLevels.logger().debug("Permission " + node.getKey() + " is undefined for player " + player.getName());
                user.data().add(node);
                data.setPermissionGiven(LevelPermissionReward.id(node), true);
                addedNodes++;
            }
        }

        int removedNodes = 0;

        for (var node : nodesToRemove) {
            var id = LevelPermissionReward.id(node);
            // One that isn't in there was given by hand
            if (!given.contains(id)) continue;
            if (user.data().remove(node).wasSuccessful()) removedNodes++;
            data.setPermissionGiven(id, false);
        }

        if (addedNodes > 0 || removedNodes > 0) {
            LuckPermsProvider.get().getUserManager().saveUser(user);
            AuroraLevels.logger().debug("Added " + addedNodes + " and removed " + removedNodes + " permission nodes for player " + player.getName());
        }
    }
}
