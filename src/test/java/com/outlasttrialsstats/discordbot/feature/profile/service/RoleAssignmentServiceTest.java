package com.outlasttrialsstats.discordbot.feature.profile.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.outlasttrialsstats.backend.api.model.ActiveReagentSkillType;
import com.outlasttrialsstats.discordbot.entity.EnumRoleMapping;
import com.outlasttrialsstats.discordbot.entity.GuildServer;
import com.outlasttrialsstats.discordbot.entity.RankedRoleMapping;
import com.outlasttrialsstats.discordbot.feature.setup.RoleCategory;
import com.outlasttrialsstats.discordbot.feature.setup.service.RoleMappingService;
import com.outlasttrialsstats.discordbot.feature.setup.service.RoleMappingService.MappedRole;
import com.outlasttrialsstats.discordbot.repository.GuildServerRepository;
import com.outlasttrialsstats.discordbot.shared.LinkedMembers;
import com.outlasttrialsstats.discordbot.shared.LinkedProfile;
import com.outlasttrialsstats.discordbot.shared.ProfileLookup;
import com.outlasttrialsstats.discordbot.shared.TOTStatsApiClient;
import java.util.List;
import java.util.UUID;
import java.util.Optional;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.SelfMember;
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoleAssignmentServiceTest {

    @Mock
    private TOTStatsApiClient statsApiClient;

    @Mock
    private RoleMappingService roleMappingService;

    @Mock
    private GuildServerRepository guildServerRepository;

    @Spy
    private LinkedMembers linkedMembers;

    @InjectMocks
    private RoleAssignmentService roleAssignmentService;

    @Mock
    private Guild guild;

    @Mock
    private Member member;

    private static final String GUILD_ID = "guild-1";
    private static final String MEMBER_ID = "member-1";
    private static final UUID PROFILE_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        lenient().when(guild.getId()).thenReturn(GUILD_ID);
        lenient().when(member.getId()).thenReturn(MEMBER_ID);
    }

    @Test
    void assignRoles_memberNotVerified_returnsNotVerified() {
        when(statsApiClient.getProfile(MEMBER_ID)).thenReturn(new ProfileLookup.NotLinked());

        var result = roleAssignmentService.assignRoles(guild, member);

        assertThat(result.verified()).isFalse();
        assertThat(result.isLookupFailed()).isFalse();
        verify(roleMappingService, never()).getRankedMappings(any(), any());
    }

    @Test
    void assignRoles_notLinked_removesAllBotMappedRoles() {
        when(statsApiClient.getProfile(MEMBER_ID)).thenReturn(new ProfileLookup.NotLinked());
        when(roleMappingService.getMappedRoles(GUILD_ID)).thenReturn(List.of(
                new MappedRole("role-connected", false),
                new MappedRole("role-prestige", true),
                new MappedRole("role-platform", false)));

        Role connected = mockRole("Connected");
        Role prestige = mockRole("Prestige 20+");
        Role platform = mock(Role.class);
        Role unrelated = mock(Role.class);
        when(guild.getRoleById("role-connected")).thenReturn(connected);
        when(guild.getRoleById("role-prestige")).thenReturn(prestige);
        when(guild.getRoleById("role-platform")).thenReturn(platform);
        when(member.getRoles()).thenReturn(List.of(connected, prestige, unrelated));
        stubRemoveRole(member, connected);
        stubRemoveRole(member, prestige);

        var result = roleAssignmentService.assignRoles(guild, member);

        assertThat(result.verified()).isFalse();
        assertThat(result.removedRoles()).containsExactlyInAnyOrder("Connected", "Prestige 20+");
        verify(guild).removeRoleFromMember(member, connected);
        verify(guild).removeRoleFromMember(member, prestige);
        verify(guild, never()).removeRoleFromMember(member, platform);
        verify(guild, never()).removeRoleFromMember(member, unrelated);
        verify(guild, never()).addRoleToMember(any(), any());
    }

    @Test
    void cleanupUnverifiedMember_withPreloadedRoleIds_doesNotQueryMappings() {
        Role connected = mockRole("Connected");
        when(guild.getRoleById("role-connected")).thenReturn(connected);
        when(member.getRoles()).thenReturn(List.of(connected));
        stubRemoveRole(member, connected);

        var result = roleAssignmentService.cleanupUnverifiedMember(guild, member, List.of("role-connected"));

        assertThat(result.removedRoles()).containsExactly("Connected");
        verifyNoInteractions(roleMappingService);
    }

    @Test
    void assignRoles_lookupFailed_doesNotTouchRoles() {
        when(statsApiClient.getProfile(MEMBER_ID)).thenReturn(new ProfileLookup.Failed("503"));

        var result = roleAssignmentService.assignRoles(guild, member);

        assertThat(result.isLookupFailed()).isTrue();
        assertThat(result.verified()).isFalse();
        assertThat(result.hasChanges()).isFalse();
        verify(guild, never()).removeRoleFromMember(any(), any());
        verify(guild, never()).addRoleToMember(any(), any());
        verify(guild, never()).modifyNickname(any(), any());
        verifyNoInteractions(roleMappingService, guildServerRepository);
    }

    @Test
    void assignRoles_noMappingsConfigured_returnsEmptyChanges() {
        stubProfileWithEmptyMappings(createProfile(0, 0, 0, null));

        var result = roleAssignmentService.assignRoles(guild, member);

        assertThat(result.verified()).isTrue();
        assertThat(result.hasChanges()).isFalse();
    }

    @Test
    void assignRoles_prestigeMapping_addsCorrectRole() {
        stubProfileWithEmptyMappings(createProfile(25, 0, 0, null));

        var mapping20 = rankedMapping(20, "role-20");
        var mapping30 = rankedMapping(30, "role-30");
        when(roleMappingService.getRankedMappings(GUILD_ID, RoleCategory.PRESTIGE))
                .thenReturn(List.of(mapping20, mapping30));
        when(roleMappingService.getBestRankedMapping(GUILD_ID, RoleCategory.PRESTIGE, 25))
                .thenReturn(Optional.of(mapping20));

        Role role20 = mockRole("Prestige 20+");
        Role role30 = mock(Role.class);
        when(guild.getRoleById("role-20")).thenReturn(role20);
        when(guild.getRoleById("role-30")).thenReturn(role30);
        when(member.getRoles()).thenReturn(List.of());
        stubAddRole(member, role20);

        var result = roleAssignmentService.assignRoles(guild, member);

        assertThat(result.verified()).isTrue();
        assertThat(result.addedRoles()).containsExactly("Prestige 20+");
        verify(guild).addRoleToMember(member, role20);
        verify(guild, never()).addRoleToMember(member, role30);
    }

    @Test
    void assignRoles_memberAlreadyHasCorrectRole_noChanges() {
        stubProfileWithEmptyMappings(createProfile(25, 0, 0, null));

        var mapping20 = rankedMapping(20, "role-20");
        when(roleMappingService.getRankedMappings(GUILD_ID, RoleCategory.PRESTIGE))
                .thenReturn(List.of(mapping20));
        when(roleMappingService.getBestRankedMapping(GUILD_ID, RoleCategory.PRESTIGE, 25))
                .thenReturn(Optional.of(mapping20));

        // Plain mock — getName() is never called since no role changes occur
        Role role20 = mock(Role.class);
        when(guild.getRoleById("role-20")).thenReturn(role20);
        when(member.getRoles()).thenReturn(List.of(role20));

        var result = roleAssignmentService.assignRoles(guild, member);

        assertThat(result.addedRoles()).isEmpty();
        assertThat(result.removedRoles()).isEmpty();
        verify(guild, never()).addRoleToMember(any(), any());
        verify(guild, never()).removeRoleFromMember(any(), any());
    }

    @Test
    void assignRoles_memberHasWrongRole_removesOldAndAddsNew() {
        stubProfileWithEmptyMappings(createProfile(25, 0, 0, null));

        var mapping10 = rankedMapping(10, "role-10");
        var mapping20 = rankedMapping(20, "role-20");
        when(roleMappingService.getRankedMappings(GUILD_ID, RoleCategory.PRESTIGE))
                .thenReturn(List.of(mapping10, mapping20));
        when(roleMappingService.getBestRankedMapping(GUILD_ID, RoleCategory.PRESTIGE, 25))
                .thenReturn(Optional.of(mapping20));

        Role role10 = mockRole("Prestige 10+");
        Role role20 = mockRole("Prestige 20+");
        when(guild.getRoleById("role-10")).thenReturn(role10);
        when(guild.getRoleById("role-20")).thenReturn(role20);
        when(member.getRoles()).thenReturn(List.of(role10));
        stubAddRole(member, role20);
        stubRemoveRole(member, role10);

        var result = roleAssignmentService.assignRoles(guild, member);

        assertThat(result.addedRoles()).containsExactly("Prestige 20+");
        assertThat(result.removedRoles()).containsExactly("Prestige 10+");
        verify(guild).addRoleToMember(member, role20);
        verify(guild).removeRoleFromMember(member, role10);
    }

    @Test
    void assignRoles_enumMapping_addsSkillRole() {
        stubProfileWithEmptyMappings(createProfile(0, 0, 0, ActiveReagentSkillType.STUN));

        var stunMapping = enumMapping();
        when(roleMappingService.getEnumMappings(GUILD_ID, RoleCategory.REAGENT_RIG))
                .thenReturn(List.of(stunMapping));

        Role stunRole = mockRole("Stun");
        when(guild.getRoleById("role-stun")).thenReturn(stunRole);
        when(member.getRoles()).thenReturn(List.of());
        stubAddRole(member, stunRole);

        var result = roleAssignmentService.assignRoles(guild, member);

        assertThat(result.addedRoles()).containsExactly("Stun");
        verify(guild).addRoleToMember(member, stunRole);
    }

    @Test
    void assignRoles_roleNotFoundInGuild_skipsGracefully() {
        stubProfileWithEmptyMappings(createProfile(25, 0, 0, null));

        var mapping = rankedMapping(20, "deleted-role");
        when(roleMappingService.getRankedMappings(GUILD_ID, RoleCategory.PRESTIGE))
                .thenReturn(List.of(mapping));
        when(roleMappingService.getBestRankedMapping(GUILD_ID, RoleCategory.PRESTIGE, 25))
                .thenReturn(Optional.of(mapping));

        when(guild.getRoleById("deleted-role")).thenReturn(null);

        var result = roleAssignmentService.assignRoles(guild, member);

        assertThat(result.verified()).isTrue();
        assertThat(result.hasChanges()).isFalse();
    }

    @Test
    void assignRoles_nullProfileFields_skipsAllCategories() {
        when(statsApiClient.getProfile(MEMBER_ID)).thenReturn(
                new ProfileLookup.Found(createProfile(null, null, null, null)));

        var result = roleAssignmentService.assignRoles(guild, member);

        assertThat(result.verified()).isTrue();
        assertThat(result.hasChanges()).isFalse();
        verify(roleMappingService, never()).getRankedMappings(any(), any());
        verify(roleMappingService, never()).getEnumMappings(GUILD_ID, RoleCategory.REAGENT_RIG);
        verify(roleMappingService, never()).getEnumMappings(GUILD_ID, RoleCategory.PLATFORM);
    }

    @Test
    void assignRolesFromProfile_partialProfile_onlySyncsAvailableCategories() {
        var profile = LinkedProfile.builder().prestigeLevel(10).level(50).build();

        var prestigeMapping = new RankedRoleMapping(GUILD_ID, RoleCategory.PRESTIGE, 5, "role-prestige");
        when(roleMappingService.getRankedMappings(GUILD_ID, RoleCategory.PRESTIGE))
                .thenReturn(List.of(prestigeMapping));
        when(roleMappingService.getBestRankedMapping(GUILD_ID, RoleCategory.PRESTIGE, 10))
                .thenReturn(Optional.of(prestigeMapping));

        var levelMapping = new RankedRoleMapping(GUILD_ID, RoleCategory.LEVEL, 40, "role-level");
        when(roleMappingService.getRankedMappings(GUILD_ID, RoleCategory.LEVEL))
                .thenReturn(List.of(levelMapping));
        when(roleMappingService.getBestRankedMapping(GUILD_ID, RoleCategory.LEVEL, 50))
                .thenReturn(Optional.of(levelMapping));

        Role prestigeRole = mockRole("Prestige 5+");
        Role levelRole = mockRole("Level 40+");
        when(guild.getRoleById("role-prestige")).thenReturn(prestigeRole);
        when(guild.getRoleById("role-level")).thenReturn(levelRole);
        when(member.getRoles()).thenReturn(List.of());
        stubAddRole(member, prestigeRole);
        stubAddRole(member, levelRole);

        var result = roleAssignmentService.assignRolesFromProfile(guild, member, profile);

        assertThat(result.verified()).isTrue();
        assertThat(result.addedRoles()).containsExactlyInAnyOrder("Prestige 5+", "Level 40+");
        verify(roleMappingService, never()).getRankedMappings(GUILD_ID, RoleCategory.INVASION_RANKING);
        verify(roleMappingService, never()).getRankedMappings(GUILD_ID, RoleCategory.TOTAL_INVASION_MATCHES);
        verify(roleMappingService, never()).getRankedMappings(GUILD_ID, RoleCategory.SEASON_INVASION_POINTS);
        verify(roleMappingService, never()).getEnumMappings(GUILD_ID, RoleCategory.REAGENT_RIG);
        verify(roleMappingService, never()).getEnumMappings(GUILD_ID, RoleCategory.PLATFORM);
    }

    @Test
    void assignRoles_autoNicknameEnabled_updatesNickname() {
        var profile = createProfile(0, 0, 0, null);
        profile = profile.toBuilder().displayName("GamePlayer123").build();
        stubProfileWithEmptyMappings(profile);

        var server = new GuildServer(GUILD_ID);
        server.setAutoNickname(true);
        when(guildServerRepository.findById(GUILD_ID)).thenReturn(Optional.of(server));
        when(member.getEffectiveName()).thenReturn("OldNickname");
        stubSelfMember(true, true);

        @SuppressWarnings("unchecked")
        AuditableRestAction<Void> modifyAction = mock(AuditableRestAction.class);
        when(guild.modifyNickname(member, "GamePlayer123")).thenReturn(modifyAction);

        roleAssignmentService.assignRoles(guild, member);

        verify(guild).modifyNickname(member, "GamePlayer123");
    }

    @Test
    void assignRoles_autoNicknameLongName_truncatesToMaxCodePoints() {
        // 40 emoji (surrogate pairs): truncation must not split a code point
        String emoji = new String(Character.toChars(0x1F600));
        var profile = createProfile(0, 0, 0, null);
        profile = profile.toBuilder().displayName(emoji.repeat(40)).build();
        stubProfileWithEmptyMappings(profile);
        enableAutoNickname();
        when(member.getEffectiveName()).thenReturn("OldNickname");
        stubSelfMember(true, true);
        String expected = emoji.repeat(Member.MAX_NICKNAME_LENGTH);
        when(guild.modifyNickname(member, expected)).thenReturn(mock());

        roleAssignmentService.assignRoles(guild, member);

        verify(guild).modifyNickname(member, expected);
    }

    @Test
    void assignRoles_autoNicknameBlankName_doesNotModify() {
        var profile = createProfile(0, 0, 0, null);
        profile = profile.toBuilder().displayName("   ").build();
        stubProfileWithEmptyMappings(profile);

        roleAssignmentService.assignRoles(guild, member);

        verify(guild, never()).modifyNickname(any(), any());
        verify(guildServerRepository, never()).findById(any());
    }

    @Test
    void assignRoles_autoNicknameGuildOwner_doesNotModify() {
        var profile = createProfile(0, 0, 0, null);
        profile = profile.toBuilder().displayName("GamePlayer123").build();
        stubProfileWithEmptyMappings(profile);
        enableAutoNickname();
        when(member.getEffectiveName()).thenReturn("OldNickname");
        when(member.isOwner()).thenReturn(true);

        roleAssignmentService.assignRoles(guild, member);

        verify(guild, never()).modifyNickname(any(), any());
    }

    @Test
    void assignRoles_autoNicknameMissingPermission_doesNotModify() {
        var profile = createProfile(0, 0, 0, null);
        profile = profile.toBuilder().displayName("GamePlayer123").build();
        stubProfileWithEmptyMappings(profile);
        enableAutoNickname();
        when(member.getEffectiveName()).thenReturn("OldNickname");
        stubSelfMember(false, true);

        roleAssignmentService.assignRoles(guild, member);

        verify(guild, never()).modifyNickname(any(), any());
    }

    @Test
    void assignRoles_autoNicknameMemberAboveBot_doesNotModify() {
        var profile = createProfile(0, 0, 0, null);
        profile = profile.toBuilder().displayName("GamePlayer123").build();
        stubProfileWithEmptyMappings(profile);
        enableAutoNickname();
        when(member.getEffectiveName()).thenReturn("OldNickname");
        stubSelfMember(true, false);

        roleAssignmentService.assignRoles(guild, member);

        verify(guild, never()).modifyNickname(any(), any());
    }

    @Test
    void assignRoles_autoNicknameModifyThrows_stillReturnsResult() {
        var profile = createProfile(0, 0, 0, null);
        profile = profile.toBuilder().displayName("GamePlayer123").build();
        stubProfileWithEmptyMappings(profile);
        enableAutoNickname();
        when(member.getEffectiveName()).thenReturn("OldNickname");
        stubSelfMember(true, true);
        when(guild.modifyNickname(member, "GamePlayer123"))
                .thenThrow(new IllegalStateException("hierarchy"));

        var result = roleAssignmentService.assignRoles(guild, member);

        assertThat(result.verified()).isTrue();
    }

    @Test
    void toNickname_normalizesDisplayNames() {
        assertThat(RoleAssignmentService.toNickname("  Name  ")).isEqualTo("Name");
        assertThat(RoleAssignmentService.toNickname(null)).isNull();
        assertThat(RoleAssignmentService.toNickname("")).isNull();
        assertThat(RoleAssignmentService.toNickname("a".repeat(40))).hasSize(Member.MAX_NICKNAME_LENGTH);
    }

    private void enableAutoNickname() {
        var server = new GuildServer(GUILD_ID);
        server.setAutoNickname(true);
        when(guildServerRepository.findById(GUILD_ID)).thenReturn(Optional.of(server));
    }

    private void stubSelfMember(boolean canManageNicknames, boolean canInteract) {
        var selfMember = mock(SelfMember.class);
        when(guild.getSelfMember()).thenReturn(selfMember);
        when(selfMember.hasPermission(Permission.NICKNAME_MANAGE)).thenReturn(canManageNicknames);
        lenient().when(selfMember.canInteract(member)).thenReturn(canInteract);
    }

    @Test
    void assignRoles_autoNicknameDisabled_doesNotUpdateNickname() {
        var profile = createProfile(0, 0, 0, null);
        profile = profile.toBuilder().displayName("GamePlayer123").build();
        stubProfileWithEmptyMappings(profile);

        var server = new GuildServer(GUILD_ID);
        server.setAutoNickname(false);
        when(guildServerRepository.findById(GUILD_ID)).thenReturn(Optional.of(server));

        roleAssignmentService.assignRoles(guild, member);

        verify(guild, never()).modifyNickname(any(), any());
    }

    @Test
    void assignRoles_nicknameAlreadyCorrect_doesNotModify() {
        var profile = createProfile(0, 0, 0, null);
        profile = profile.toBuilder().displayName("GamePlayer123").build();
        stubProfileWithEmptyMappings(profile);

        when(member.getEffectiveName()).thenReturn("GamePlayer123");

        roleAssignmentService.assignRoles(guild, member);

        verify(guild, never()).modifyNickname(any(), any());
        verify(guildServerRepository, never()).findById(any());
    }

    @Test
    void assignRoles_noGuildServerEntry_doesNotUpdateNickname() {
        var profile = createProfile(0, 0, 0, null);
        profile = profile.toBuilder().displayName("GamePlayer123").build();
        stubProfileWithEmptyMappings(profile);

        when(guildServerRepository.findById(GUILD_ID)).thenReturn(Optional.empty());

        roleAssignmentService.assignRoles(guild, member);

        verify(guild, never()).modifyNickname(any(), any());
    }

    private void stubProfileWithEmptyMappings(LinkedProfile profile) {
        when(statsApiClient.getProfile(MEMBER_ID)).thenReturn(new ProfileLookup.Found(profile));
        lenient().when(roleMappingService.getRankedMappings(eq(GUILD_ID), any())).thenReturn(List.of());
        lenient().when(roleMappingService.getEnumMappings(eq(GUILD_ID), any())).thenReturn(List.of());
    }

    private void stubAddRole(Member member, Role role) {
        when(guild.addRoleToMember(member, role)).thenReturn(mock());
    }

    private void stubRemoveRole(Member member, Role role) {
        when(guild.removeRoleFromMember(member, role)).thenReturn(mock());
    }

    private LinkedProfile createProfile(Integer prestige, Integer level,
                                                 Integer totalInvasionMatches, ActiveReagentSkillType skill) {
        return LinkedProfile.builder()
                .profileId(PROFILE_ID)
                .prestigeLevel(prestige)
                .level(level)
                .invasionMatchesPlayed(totalInvasionMatches)
                .rig(skill)
                .build();
    }

    private RankedRoleMapping rankedMapping(int minRank, String roleId) {
        return new RankedRoleMapping(GUILD_ID, RoleCategory.PRESTIGE, minRank, roleId);
    }

    private EnumRoleMapping enumMapping() {
        return new EnumRoleMapping(GUILD_ID, RoleCategory.REAGENT_RIG, "STUN", "role-stun");
    }

    private Role mockRole(String name) {
        Role role = mock(Role.class);
        when(role.getName()).thenReturn(name);
        return role;
    }
}
