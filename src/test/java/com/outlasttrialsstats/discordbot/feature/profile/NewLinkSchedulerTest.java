package com.outlasttrialsstats.discordbot.feature.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.outlasttrialsstats.discordbot.feature.profile.service.RoleAssignmentService;
import com.outlasttrialsstats.discordbot.shared.LinkedMembers;
import com.outlasttrialsstats.discordbot.shared.LinkedProfile;
import com.outlasttrialsstats.discordbot.shared.TOTStatsApiClient;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.requests.ErrorResponse;
import net.dv8tion.jda.api.requests.restaction.CacheRestAction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NewLinkSchedulerTest {

    private static final String USER_ID = "111111111111111111";
    private static final UUID PROFILE_ID = UUID.randomUUID();

    @Mock
    private JDA jda;

    @Mock
    private TOTStatsApiClient statsApiClient;

    @Mock
    private RoleAssignmentService roleAssignmentService;

    @Spy
    private LinkedMembers linkedMembers;

    @InjectMocks
    private NewLinkScheduler newLinkScheduler;

    @Test
    void withoutUnlinkedMembersNothingIsAsked() {
        newLinkScheduler.checkUnlinkedMembers();

        verifyNoInteractions(statsApiClient, jda);
    }

    @Test
    void aNewLinkGetsRolesInEveryGuildOnce() {
        Guild first = mock(Guild.class);
        Guild second = mock(Guild.class);
        Member firstMember = mock(Member.class);
        Member secondMember = mock(Member.class);
        CacheRestAction<Member> firstAction = retrieve(first);
        when(firstAction.complete()).thenReturn(firstMember);
        CacheRestAction<Member> secondAction = retrieve(second);
        when(secondAction.complete()).thenReturn(secondMember);
        when(jda.getGuilds()).thenReturn(List.of(first, second));
        linkedMembers.unlinked(USER_ID);
        linkFound();

        newLinkScheduler.checkUnlinkedMembers();
        newLinkScheduler.checkUnlinkedMembers();

        verify(roleAssignmentService, times(1)).assignRolesFromProfile(eq(first), eq(firstMember), any());
        verify(roleAssignmentService, times(1)).assignRolesFromProfile(eq(second), eq(secondMember), any());
        verify(statsApiClient, times(1)).getProfiles(List.of(USER_ID));
        assertThat(linkedMembers.discordUserId(PROFILE_ID)).contains(USER_ID);
    }

    @Test
    void aGuildWithoutTheMemberIsSkipped() {
        Guild guild = mock(Guild.class);
        CacheRestAction<Member> action = retrieve(guild);
        ErrorResponseException unknownMember = error(ErrorResponse.UNKNOWN_MEMBER);
        when(action.complete()).thenThrow(unknownMember);
        when(jda.getGuilds()).thenReturn(List.of(guild));
        linkedMembers.unlinked(USER_ID);
        linkFound();

        newLinkScheduler.checkUnlinkedMembers();

        verifyNoInteractions(roleAssignmentService);
        assertThat(linkedMembers.unlinked()).isEmpty();
    }

    @Test
    void aFailedGuildIsTriedAgain() {
        Guild guild = mock(Guild.class);
        Member member = mock(Member.class);
        CacheRestAction<Member> action = retrieve(guild);
        ErrorResponseException serverError = error(ErrorResponse.SERVER_ERROR);
        when(action.complete()).thenThrow(serverError).thenReturn(member);
        when(jda.getGuilds()).thenReturn(List.of(guild));
        linkedMembers.unlinked(USER_ID);
        linkFound();

        newLinkScheduler.checkUnlinkedMembers();
        assertThat(linkedMembers.unlinked()).containsExactly(USER_ID);

        newLinkScheduler.checkUnlinkedMembers();
        verify(roleAssignmentService).assignRolesFromProfile(eq(guild), eq(member), any());
        assertThat(linkedMembers.unlinked()).isEmpty();
    }

    @Test
    void aFailedRequestStopsTheRound() {
        for (int i = 0; i <= TOTStatsApiClient.MAX_BATCH_SIZE; i++) {
            linkedMembers.unlinked("user-" + i);
        }
        when(statsApiClient.getProfiles(anyList())).thenReturn(Optional.empty());

        newLinkScheduler.checkUnlinkedMembers();

        verify(statsApiClient, times(1)).getProfiles(anyList());
        verify(jda, never()).getGuilds();
    }

    private void linkFound() {
        when(statsApiClient.getProfiles(List.of(USER_ID))).thenReturn(Optional.of(Map.of(
                USER_ID, LinkedProfile.builder().profileId(PROFILE_ID).build())));
    }

    @SuppressWarnings("unchecked")
    private static CacheRestAction<Member> retrieve(Guild guild) {
        CacheRestAction<Member> action = mock(CacheRestAction.class);
        when(guild.retrieveMemberById(USER_ID)).thenReturn(action);
        return action;
    }

    private static ErrorResponseException error(ErrorResponse response) {
        ErrorResponseException exception = mock(ErrorResponseException.class);
        when(exception.getErrorResponse()).thenReturn(response);
        return exception;
    }
}
