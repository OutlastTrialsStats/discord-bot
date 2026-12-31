package com.outlasttrialsstats.discordbot.feature.profile.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.outlasttrialsstats.discordbot.feature.profile.service.RoleAssignmentService;
import com.outlasttrialsstats.discordbot.shared.LinkedProfile;
import com.outlasttrialsstats.discordbot.shared.ProfileLookup;
import com.outlasttrialsstats.discordbot.shared.TOTStatsApiClient;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MemberJoinListenerTest {

    @Mock
    private TOTStatsApiClient statsApiClient;

    @Mock
    private RoleAssignmentService roleAssignmentService;

    @Mock
    private Guild guild;

    @InjectMocks
    private MemberJoinListener listener;

    @Test
    void joinedMembersAreLookedUpTogether() {
        Member linked = join("1", false);
        Member unlinked = join("2", false);
        join("3", true);
        when(statsApiClient.getProfiles(List.of("1", "2")))
                .thenReturn(Optional.of(Map.of("1", LinkedProfile.builder().build())));

        listener.assignRolesToJoinedMembers();
        listener.assignRolesToJoinedMembers();

        verify(statsApiClient, times(1)).getProfiles(anyList());
        verify(roleAssignmentService).assignRoles(eq(guild), eq(linked), isA(ProfileLookup.Found.class));
        verify(roleAssignmentService).assignRoles(eq(guild), eq(unlinked), isA(ProfileLookup.NotLinked.class));
    }

    @Test
    void aFailedLookupLeavesTheRoles() {
        join("1", false);
        when(statsApiClient.getProfiles(anyList())).thenReturn(Optional.empty());

        listener.assignRolesToJoinedMembers();

        verifyNoInteractions(roleAssignmentService);
    }

    @Test
    void manyJoinsAreSplitIntoBatches() {
        for (int i = 0; i <= TOTStatsApiClient.MAX_BATCH_SIZE; i++) {
            join("user-" + i, false);
        }
        when(statsApiClient.getProfiles(anyList())).thenReturn(Optional.of(Map.of()));

        listener.assignRolesToJoinedMembers();

        ArgumentCaptor<List<String>> batches = ArgumentCaptor.captor();
        verify(statsApiClient, times(2)).getProfiles(batches.capture());
        assertThat(batches.getAllValues()).extracting(List::size)
                .containsExactly(TOTStatsApiClient.MAX_BATCH_SIZE, 1);
        verify(roleAssignmentService, times(TOTStatsApiClient.MAX_BATCH_SIZE + 1))
                .assignRoles(eq(guild), any(), any(ProfileLookup.class));
    }

    private Member join(String id, boolean bot) {
        User user = mock(User.class);
        when(user.isBot()).thenReturn(bot);
        Member member = mock(Member.class);
        when(member.getUser()).thenReturn(user);
        lenient().when(member.getId()).thenReturn(id);
        lenient().when(member.getGuild()).thenReturn(guild);
        GuildMemberJoinEvent event = mock(GuildMemberJoinEvent.class);
        when(event.getMember()).thenReturn(member);
        lenient().when(event.getGuild()).thenReturn(guild);
        listener.onGuildMemberJoin(event);
        return member;
    }
}
