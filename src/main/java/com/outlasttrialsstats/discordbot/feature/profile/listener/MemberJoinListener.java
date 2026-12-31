package com.outlasttrialsstats.discordbot.feature.profile.listener;

import com.outlasttrialsstats.discordbot.feature.profile.service.RoleAssignmentService;
import com.outlasttrialsstats.discordbot.shared.LinkedProfile;
import com.outlasttrialsstats.discordbot.shared.ProfileLookup;
import com.outlasttrialsstats.discordbot.shared.TOTStatsApiClient;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MemberJoinListener extends ListenerAdapter {

    private final TOTStatsApiClient statsApiClient;
    private final RoleAssignmentService roleAssignmentService;

    private final Queue<Member> joinedMembers = new ConcurrentLinkedQueue<>();

    @Override
    public void onGuildMemberJoin(GuildMemberJoinEvent event) {
        Member member = event.getMember();
        if (member.getUser().isBot()) {
            return;
        }

        log.info("Member {} joined guild {}", member.getId(), event.getGuild().getId());
        joinedMembers.add(member);
    }

    @Scheduled(fixedDelayString = "30s")
    public void assignRolesToJoinedMembers() {
        while (!joinedMembers.isEmpty()) {
            assignRoles(nextBatch());
        }
    }

    private List<Member> nextBatch() {
        return Stream.generate(joinedMembers::poll)
                .limit(TOTStatsApiClient.MAX_BATCH_SIZE)
                .takeWhile(Objects::nonNull)
                .toList();
    }

    private void assignRoles(List<Member> members) {
        Optional<Map<String, LinkedProfile>> profiles = statsApiClient.getProfiles(
                members.stream().map(Member::getId).distinct().toList());
        if (profiles.isEmpty()) {
            log.warn("Could not look up the profiles of {} joined members, roles left untouched", members.size());
            return;
        }

        for (Member member : members) {
            LinkedProfile profile = profiles.get().get(member.getId());
            ProfileLookup lookup = profile == null
                    ? new ProfileLookup.NotLinked() : new ProfileLookup.Found(profile);
            try {
                roleAssignmentService.assignRoles(member.getGuild(), member, lookup);
            } catch (Exception e) {
                log.warn("Failed to assign roles to joined member {} in guild {}: {}",
                        member.getId(), member.getGuild().getId(), e.getMessage());
            }
        }
    }
}
