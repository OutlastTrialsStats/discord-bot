package com.outlasttrialsstats.discordbot.feature.profile.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.outlasttrialsstats.backend.api.model.DiscordUser;
import com.outlasttrialsstats.backend.api.model.Player;
import com.outlasttrialsstats.discordbot.entity.GuildServer;
import com.outlasttrialsstats.discordbot.feature.profile.dto.GuildSyncResult;
import com.outlasttrialsstats.discordbot.feature.profile.dto.RoleAssignmentResult;
import com.outlasttrialsstats.discordbot.repository.GuildServerRepository;
import com.outlasttrialsstats.discordbot.shared.LinkedMembers;
import com.outlasttrialsstats.discordbot.shared.LinkedProfile;
import com.outlasttrialsstats.discordbot.shared.TOTStatsApiClient;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GuildSyncServiceTest {

    private static final String GUILD_ID = "guild-1";

    @Mock
    private RoleAssignmentService roleAssignmentService;

    @Mock
    private TOTStatsApiClient statsApiClient;

    @Mock
    private GuildServerRepository guildServerRepository;

    @Spy
    private LinkedMembers linkedMembers;

    @InjectMocks
    private GuildSyncService guildSyncService;

    @Mock
    private Guild guild;

    @BeforeEach
    void setUp() {
        lenient().when(guild.getId()).thenReturn(GUILD_ID);
    }

    @Test
    void guildSyncGuard_onlyOneSyncPerGuild() {
        assertThat(guildSyncService.tryStartGuildSync(GUILD_ID)).isTrue();
        assertThat(guildSyncService.tryStartGuildSync(GUILD_ID)).isFalse();
        assertThat(guildSyncService.tryStartGuildSync("guild-2")).isTrue();

        guildSyncService.finishGuildSync(GUILD_ID);

        assertThat(guildSyncService.tryStartGuildSync(GUILD_ID)).isTrue();
    }

    @Test
    void syncMembers_countsFoundNotLinkedAndFailedSeparately() {
        var updated = mockMember("user-1", false);
        var unchanged = mockMember("user-2", false);
        var unverified = mockMember("user-3", false);
        var throwing = mockMember("user-4", false);
        when(statsApiClient.getProfiles(anyList())).thenReturn(Optional.of(bulkResponse(
                entry("user-1"), entry("user-2"), entry("user-4"))));
        when(roleAssignmentService.assignRolesFromProfile(eq(guild), eq(updated), any()))
                .thenReturn(RoleAssignmentResult.of(List.of("Role"), List.of()));
        when(roleAssignmentService.assignRolesFromProfile(eq(guild), eq(unchanged), any()))
                .thenReturn(RoleAssignmentResult.of(List.of(), List.of()));
        when(roleAssignmentService.assignRolesFromProfile(eq(guild), eq(throwing), any()))
                .thenThrow(new IllegalStateException("boom"));

        var result = guildSyncService.syncMembers(guild, List.of(updated, unchanged, unverified, throwing));

        assertThat(result).isEqualTo(new GuildSyncResult(1, 1, 1, 1));
        verify(roleAssignmentService).cleanupUnverifiedMember(eq(guild), eq(unverified), any());
    }

    @Test
    void syncMembers_apiFails_countsAsFailedAndLeavesRolesUntouched() {
        var member = mockMember("user-1", false);
        when(statsApiClient.getProfiles(List.of("user-1"))).thenReturn(Optional.empty());

        var result = guildSyncService.syncMembers(guild, List.of(member));

        assertThat(result).isEqualTo(new GuildSyncResult(0, 0, 0, 1));
        verify(roleAssignmentService, never()).assignRolesFromProfile(any(), any(), any());
        verify(roleAssignmentService, never()).cleanupUnverifiedMember(any(), any(), any());
        verify(guildServerRepository, never()).save(any());
    }

    @Test
    void syncMembers_oneBatchFails_doesNotOverwriteVerifiedCountOrCleanUpFailedBatch() {
        List<Member> members = new ArrayList<>();
        for (int i = 0; i < 75; i++) {
            members.add(mockMember("user-" + i, false));
        }
        when(statsApiClient.getProfiles(anyList()))
                .thenReturn(Optional.of(bulkResponse(entry("user-0"))))
                .thenReturn(Optional.empty());
        when(roleAssignmentService.assignRolesFromProfile(any(), any(), any()))
                .thenReturn(RoleAssignmentResult.of(List.of(), List.of()));
        List<String> mappedRoleIds = List.of("role-1", "role-2");
        when(roleAssignmentService.getMappedRoleIds(GUILD_ID)).thenReturn(mappedRoleIds);

        var result = guildSyncService.syncMembers(guild, members);

        // user-1..user-49 are confirmed missing in batch 1; batch 2 (user-50..74) failed entirely
        assertThat(result).isEqualTo(new GuildSyncResult(0, 1, 49, 25));
        // the guild's mapped role ids are loaded once and shared by all 49 cleanups
        verify(roleAssignmentService, times(1)).getMappedRoleIds(GUILD_ID);
        verify(roleAssignmentService, times(49)).cleanupUnverifiedMember(eq(guild), any(), eq(mappedRoleIds));
        for (int i = 50; i < 75; i++) {
            verify(roleAssignmentService, never()).cleanupUnverifiedMember(eq(guild), eq(members.get(i)), any());
        }
        verify(guildServerRepository, never()).save(any());
    }

    @Test
    void syncMembers_allBatchesSucceed_savesVerifiedCount() {
        var member = mockMember("user-1", false);
        when(statsApiClient.getProfiles(List.of("user-1"))).thenReturn(Optional.of(bulkResponse(entry("user-1"))));
        when(roleAssignmentService.assignRolesFromProfile(any(), any(), any()))
                .thenReturn(RoleAssignmentResult.of(List.of(), List.of()));
        when(guildServerRepository.findById(GUILD_ID)).thenReturn(Optional.empty());

        guildSyncService.syncMembers(guild, List.of(member));

        var serverCaptor = ArgumentCaptor.forClass(GuildServer.class);
        verify(guildServerRepository).save(serverCaptor.capture());
        assertThat(serverCaptor.getValue().getVerifiedMemberCount()).isEqualTo(1);
    }

    @Test
    void syncMembers_verifiedMember_assignsRolesWithMappedProfile() {
        var member = mockMember("user-1", false);
        var entry = entry("user-1");
        entry.getPlayer().setPrestigeLevel(10);
        entry.getPlayer().setLevel(50);
        entry.getPlayer().setDisplayName("Player");
        when(statsApiClient.getProfiles(List.of("user-1"))).thenReturn(Optional.of(bulkResponse(entry)));
        when(roleAssignmentService.assignRolesFromProfile(any(), any(), any()))
                .thenReturn(RoleAssignmentResult.of(List.of("Prestige"), List.of()));

        guildSyncService.syncMembers(guild, List.of(member));

        var profileCaptor = ArgumentCaptor.forClass(LinkedProfile.class);
        verify(roleAssignmentService).assignRolesFromProfile(eq(guild), eq(member), profileCaptor.capture());
        var profile = profileCaptor.getValue();
        assertThat(profile.prestigeLevel()).isEqualTo(10);
        assertThat(profile.level()).isEqualTo(50);
        assertThat(profile.displayName()).isEqualTo("Player");
    }

    @Test
    void syncMembers_failedLookup_stopsTheSync() {
        List<Member> members = new ArrayList<>();
        for (int i = 0; i < 125; i++) {
            members.add(mockMember("user-" + i, false));
        }
        when(statsApiClient.getProfiles(anyList())).thenReturn(Optional.empty());

        var result = guildSyncService.syncMembers(guild, members);

        assertThat(result).isEqualTo(new GuildSyncResult(0, 0, 0, 125));
        verify(statsApiClient, times(1)).getProfiles(anyList());
    }

    @Test
    void syncMembers_botMembers_excludedFromApiCallAndCounts() {
        var bot = mockMember("bot-1", true);
        var human = mockMember("user-1", false);
        when(statsApiClient.getProfiles(List.of("user-1"))).thenReturn(Optional.of(bulkResponse()));

        var result = guildSyncService.syncMembers(guild, List.of(bot, human));

        assertThat(result).isEqualTo(new GuildSyncResult(0, 0, 1, 0));
        verify(roleAssignmentService, never()).cleanupUnverifiedMember(eq(guild), eq(bot), any());
    }

    @Test
    void syncMembers_moreThanOneBatch_batchesRequests() {
        List<Member> members = new ArrayList<>();
        for (int i = 0; i < 75; i++) {
            members.add(mockMember("user-" + i, false));
        }
        when(statsApiClient.getProfiles(anyList())).thenReturn(Optional.of(bulkResponse()));

        guildSyncService.syncMembers(guild, members);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> idsCaptor = ArgumentCaptor.forClass(List.class);
        verify(statsApiClient, times(2)).getProfiles(idsCaptor.capture());
        assertThat(idsCaptor.getAllValues().get(0)).hasSize(TOTStatsApiClient.MAX_BATCH_SIZE);
        assertThat(idsCaptor.getAllValues().get(1)).hasSize(25);
    }

    private Member mockMember(String id, boolean isBot) {
        var member = mock(Member.class);
        var user = mock(User.class);
        lenient().when(member.getId()).thenReturn(id);
        when(member.getUser()).thenReturn(user);
        when(user.isBot()).thenReturn(isBot);
        return member;
    }

    private Map<String, LinkedProfile> bulkResponse(DiscordUser... entries) {
        return Arrays.stream(entries).collect(Collectors.toMap(DiscordUser::getDiscordUserId, LinkedProfile::of));
    }

    private DiscordUser entry(String discordUserId) {
        return new DiscordUser().discordUserId(discordUserId).player(new Player().profileId(UUID.randomUUID()));
    }
}
