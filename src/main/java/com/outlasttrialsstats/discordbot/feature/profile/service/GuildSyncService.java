package com.outlasttrialsstats.discordbot.feature.profile.service;

import com.outlasttrialsstats.discordbot.entity.GuildServer;
import com.outlasttrialsstats.discordbot.feature.profile.dto.GuildSyncResult;
import com.outlasttrialsstats.discordbot.repository.GuildServerRepository;
import com.outlasttrialsstats.discordbot.shared.LinkedMembers;
import com.outlasttrialsstats.discordbot.shared.LinkedProfile;
import com.outlasttrialsstats.discordbot.shared.TOTStatsApiClient;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class GuildSyncService {

    private final RoleAssignmentService roleAssignmentService;
    private final TOTStatsApiClient statsApiClient;
    private final GuildServerRepository guildServerRepository;
    private final LinkedMembers linkedMembers;

    private final Set<String> syncsInProgress = ConcurrentHashMap.newKeySet();

    public boolean tryStartGuildSync(String guildId) {
        return syncsInProgress.add(guildId);
    }

    public void finishGuildSync(String guildId) {
        syncsInProgress.remove(guildId);
    }

    public GuildSyncResult syncMembers(Guild guild, List<Member> members) {
        List<Member> nonBotMembers = members.stream()
                .filter(m -> !m.getUser().isBot())
                .toList();

        int updated = 0;
        int unchanged = 0;
        int unverified = 0;
        int failed = 0;
        boolean complete = true;
        List<String> mappedRoleIds = null;

        for (int i = 0; i < nonBotMembers.size(); i += TOTStatsApiClient.MAX_BATCH_SIZE) {
            List<Member> batch = nonBotMembers.subList(i, Math.min(i + TOTStatsApiClient.MAX_BATCH_SIZE, nonBotMembers.size()));
            List<String> discordIds = batch.stream().map(Member::getId).toList();

            var profiles = statsApiClient.getProfiles(discordIds);
            if (profiles.isEmpty()) {
                log.warn("Profile lookup failed in guild {}, stopping the sync",
                        guild.getId());
                complete = false;
                failed = nonBotMembers.size() - updated - unchanged - unverified;
                break;
            }

            for (Member member : batch) {
                LinkedProfile profile = profiles.get().get(member.getId());
                try {
                    if (profile == null) {
                        if (mappedRoleIds == null) {
                            mappedRoleIds = roleAssignmentService.getMappedRoleIds(guild.getId());
                        }
                        roleAssignmentService.cleanupUnverifiedMember(guild, member, mappedRoleIds);
                        unverified++;
                        continue;
                    }

                    linkedMembers.linked(member.getId(), profile.profileId());
                    var result = roleAssignmentService.assignRolesFromProfile(guild, member, profile);
                    if (result.hasChanges()) {
                        updated++;
                    } else {
                        unchanged++;
                    }
                } catch (Exception e) {
                    log.warn("Failed to sync roles for member {} in guild {}: {}",
                            member.getId(), guild.getId(), e.getMessage());
                    failed++;
                }
            }
        }

        if (complete) {
            saveVerifiedMemberCount(guild, updated + unchanged);
        } else {
            log.warn("Not updating verified member count for guild {}: the sync was stopped",
                    guild.getId());
        }

        log.info("Role sync for guild {}: {} updated, {} unchanged, {} unverified, {} failed",
                guild.getId(), updated, unchanged, unverified, failed);
        return new GuildSyncResult(updated, unchanged, unverified, failed);
    }

    private void saveVerifiedMemberCount(Guild guild, int verified) {
        try {
            GuildServer server = guildServerRepository.findById(guild.getId())
                    .orElseGet(() -> new GuildServer(guild.getId()));
            server.setVerifiedMemberCount(verified);
            guildServerRepository.save(server);
        } catch (Exception e) {
            log.warn("Failed to save verified member count for guild {}: {}", guild.getId(), e.getMessage());
        }
    }
}
