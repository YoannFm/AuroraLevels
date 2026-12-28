package gg.auroramc.levels.hooks.luckperms;

import gg.auroramc.aurora.api.message.Placeholder;
import gg.auroramc.aurora.api.reward.PermissionReward;
import gg.auroramc.levels.AuroraLevels;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.NodeEqualityPredicate;
import net.luckperms.api.util.Tristate;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Remembers which permissions a level gave, so that {@link PermissionCorrector} never takes away one given by hand.
 */
public class LevelPermissionReward extends PermissionReward {
    private final AuroraLevels plugin;

    public LevelPermissionReward(AuroraLevels plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(Player player, long level, List<Placeholder<?>> placeholders) {
        var user = LuckPermsProvider.get().getUserManager().getUser(player.getUniqueId());
        var data = plugin.getLeveler().getUserData(player);
        // Otherwise the first correction will find them
        if (user != null && data.getGivenPermissions() != null) {
            for (var node : buildNodes(player, placeholders)) {
                if (!isPresent(user, node)) data.setPermissionGiven(id(node), true);
            }
        }
        super.execute(player, level, placeholders);
    }

    static boolean isPresent(User user, Node node) {
        return user.data().contains(node, NodeEqualityPredicate.EXACT) != Tristate.UNDEFINED;
    }

    static String id(Node node) {
        var contexts = node.getContexts().toSet().stream()
                .map(context -> " " + context.getKey() + "=" + context.getValue()).sorted().collect(Collectors.joining());
        return (node.getValue() ? "" : "-") + node.getKey() + contexts;
    }
}
