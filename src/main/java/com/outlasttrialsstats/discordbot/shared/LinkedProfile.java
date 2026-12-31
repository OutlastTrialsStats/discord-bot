package com.outlasttrialsstats.discordbot.shared;

import com.outlasttrialsstats.backend.api.model.ActiveReagentSkillType;
import com.outlasttrialsstats.backend.api.model.DiscordUser;
import com.outlasttrialsstats.backend.api.model.InvasionRanking;
import com.outlasttrialsstats.backend.api.model.PlatformType;
import com.outlasttrialsstats.backend.api.model.Player;
import com.outlasttrialsstats.backend.api.model.PlayerInvasion;
import com.outlasttrialsstats.backend.api.model.PlayerStats;
import java.util.Objects;
import java.util.UUID;
import lombok.Builder;

@Builder(toBuilder = true)
public record LinkedProfile(UUID profileId, String displayName, Integer prestigeLevel, Integer level,
                            PlatformType platform, ActiveReagentSkillType rig, InvasionRanking invasionRanking,
                            Integer invasionMatchesPlayed, Integer invasionPoints) {

    public static LinkedProfile of(DiscordUser user) {
        Player player = Objects.requireNonNullElseGet(user.getPlayer(), Player::new);
        PlayerStats stats = Objects.requireNonNullElseGet(user.getStats(), PlayerStats::new);
        PlayerInvasion invasion = Objects.requireNonNullElseGet(stats.getInvasion(), PlayerInvasion::new);
        return new LinkedProfile(player.getProfileId(), player.getDisplayName(), player.getPrestigeLevel(),
                player.getLevel(), player.getPlatform(), stats.getRig(), invasion.getRanking(),
                invasion.getMatchesPlayed(), invasion.getPoints());
    }
}
