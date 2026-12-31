package com.outlasttrialsstats.discordbot.shared;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class LinkedMembers {

    private final Map<String, UUID> profileIds = new HashMap<>();
    private final Map<UUID, String> discordUserIds = new HashMap<>();
    private final Set<String> unlinked = new HashSet<>();

    public synchronized void linked(String discordUserId, UUID profileId) {
        forget(discordUserId);
        if (profileId == null) {
            return;
        }
        profileIds.put(discordUserId, profileId);
        discordUserIds.put(profileId, discordUserId);
    }

    public synchronized void unlinked(String discordUserId) {
        forget(discordUserId);
        unlinked.add(discordUserId);
    }

    public synchronized void left(String discordUserId) {
        unlinked.remove(discordUserId);
    }

    private void forget(String discordUserId) {
        unlinked.remove(discordUserId);
        UUID profileId = profileIds.remove(discordUserId);
        if (profileId != null) {
            discordUserIds.remove(profileId, discordUserId);
        }
    }

    public synchronized Optional<String> discordUserId(UUID profileId) {
        return Optional.ofNullable(discordUserIds.get(profileId));
    }

    public synchronized List<String> unlinked() {
        return List.copyOf(unlinked);
    }
}
