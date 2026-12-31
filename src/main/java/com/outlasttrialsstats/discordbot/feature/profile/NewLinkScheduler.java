package com.outlasttrialsstats.discordbot.feature.profile;

import com.outlasttrialsstats.discordbot.feature.profile.service.RoleAssignmentService;
import com.outlasttrialsstats.discordbot.shared.LinkedMembers;
import com.outlasttrialsstats.discordbot.shared.LinkedProfile;
import com.outlasttrialsstats.discordbot.shared.TOTStatsApiClient;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Gatherers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.requests.ErrorResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty("totstats.sync.new-links-interval")
@RequiredArgsConstructor
@Slf4j
public class NewLinkScheduler {

    private final JDA jda;
    private final TOTStatsApiClient statsApiClient;
    private final RoleAssignmentService roleAssignmentService;
    private final LinkedMembers linkedMembers;

    @Scheduled(fixedDelayString = "${totstats.sync.new-links-interval}",
            initialDelayString = "${totstats.sync.new-links-interval}")
    public void checkUnlinkedMembers() {
        List<List<String>> batches = linkedMembers.unlinked().stream()
                .gather(Gatherers.windowFixed(TOTStatsApiClient.MAX_BATCH_SIZE)).toList();
        for (List<String> batch : batches) {
            Optional<Map<String, LinkedProfile>> profiles = statsApiClient.getProfiles(batch);
            if (profiles.isEmpty()) {
                return;
            }
            profiles.get().forEach(this::assignRoles);
        }
    }

    private void assignRoles(String discordUserId, LinkedProfile profile) {
        log.info("Discord user {} linked the profile {}", discordUserId, profile.profileId());

        boolean complete = true;
        for (Guild guild : jda.getGuilds()) {
            complete &= assignRoles(guild, discordUserId, profile);
        }
        if (complete) {
            linkedMembers.linked(discordUserId, profile.profileId());
        }
    }

    private boolean assignRoles(Guild guild, String discordUserId, LinkedProfile profile) {
        try {
            Member member = guild.retrieveMemberById(discordUserId).complete();
            roleAssignmentService.assignRolesFromProfile(guild, member, profile);
            return true;
        } catch (ErrorResponseException e) {
            if (e.getErrorResponse() == ErrorResponse.UNKNOWN_MEMBER
                    || e.getErrorResponse() == ErrorResponse.UNKNOWN_USER) {
                return true;
            }
            log.warn("Failed to retrieve member {} in guild {}, retrying later: {}",
                    discordUserId, guild.getId(), e.getMessage());
            return false;
        } catch (Exception e) {
            log.warn("Failed to assign roles to member {} in guild {}, retrying later: {}",
                    discordUserId, guild.getId(), e.getMessage());
            return false;
        }
    }
}
