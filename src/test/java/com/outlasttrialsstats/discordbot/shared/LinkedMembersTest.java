package com.outlasttrialsstats.discordbot.shared;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class LinkedMembersTest {

    private static final UUID PROFILE_ID = UUID.randomUUID();

    private final LinkedMembers linkedMembers = new LinkedMembers();

    @Test
    void aLinkedMemberIsFoundByProfile() {
        linkedMembers.unlinked("1");
        linkedMembers.linked("1", PROFILE_ID);

        assertThat(linkedMembers.discordUserId(PROFILE_ID)).contains("1");
        assertThat(linkedMembers.unlinked()).isEmpty();
    }

    @Test
    void anotherMainProfileReplacesTheOldOne() {
        UUID other = UUID.randomUUID();
        linkedMembers.linked("1", PROFILE_ID);
        linkedMembers.linked("1", other);

        assertThat(linkedMembers.discordUserId(PROFILE_ID)).isEmpty();
        assertThat(linkedMembers.discordUserId(other)).contains("1");
    }

    @Test
    void aMemberWhoLeftIsNoLongerWaitedFor() {
        linkedMembers.unlinked("1");
        linkedMembers.linked("2", PROFILE_ID);
        linkedMembers.left("1");
        linkedMembers.left("2");

        assertThat(linkedMembers.unlinked()).isEmpty();
        assertThat(linkedMembers.discordUserId(PROFILE_ID)).contains("2");
    }

    @Test
    void aProfileThatMovedKeepsItsNewOwner() {
        linkedMembers.linked("1", PROFILE_ID);
        linkedMembers.linked("2", PROFILE_ID);
        linkedMembers.unlinked("1");

        assertThat(linkedMembers.discordUserId(PROFILE_ID)).contains("2");
        assertThat(linkedMembers.unlinked()).containsExactly("1");
    }
}
