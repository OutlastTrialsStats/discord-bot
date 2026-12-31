package com.outlasttrialsstats.discordbot.feature.communityevent;

import com.outlasttrialsstats.backend.api.model.CommunityEventArt;
import com.outlasttrialsstats.backend.api.model.CommunityEventMilestone;
import com.outlasttrialsstats.backend.api.model.CommunityEventType;
import com.outlasttrialsstats.backend.api.model.CommunityEvent;
import com.outlasttrialsstats.discordbot.shared.SiteLinks;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

public final class CommunityEvents {

    public enum Status { LIVE, UPCOMING, ENDED }

    private static final CommunityEventArt NO_ART = new CommunityEventArt();

    private CommunityEvents() {
    }

    public static Optional<CommunityEvent> find(List<CommunityEvent> events, String eventId) {
        return events.stream().filter(event -> event.getId().equals(eventId)).findFirst();
    }

    public static Optional<CommunityEvent> resolve(List<CommunityEvent> events, String eventId,
                                                          Instant now) {
        return eventId == null ? selectCurrent(events, now) : find(events, eventId);
    }

    public static Optional<CommunityEvent> selectCurrent(List<CommunityEvent> events, Instant now) {
        List<CommunityEvent> timed = events.stream()
                .filter(event -> event.getType() == CommunityEventType.EVENT)
                .toList();
        return latest(timed, event -> status(event, now) == Status.LIVE,
                        event -> Objects.requireNonNullElse(instant(event.getStartsAt()), Instant.MIN))
                .or(() -> timed.stream()
                        .filter(event -> status(event, now) == Status.UPCOMING)
                        .min(Comparator.comparing(event -> instant(event.getStartsAt()))))
                .or(() -> latest(timed, event -> event.getEndsAt() != null, event -> instant(event.getEndsAt())));
    }

    private static Optional<CommunityEvent> latest(List<CommunityEvent> events,
                                                          Predicate<CommunityEvent> filter,
                                                          Function<CommunityEvent, Instant> key) {
        return events.stream().filter(filter).max(Comparator.comparing(key));
    }

    public static Status status(CommunityEvent event, Instant now) {
        if (Boolean.TRUE.equals(event.getActive())) {
            return Status.LIVE;
        }
        Instant startsAt = instant(event.getStartsAt());
        return startsAt != null && startsAt.isAfter(now) ? Status.UPCOMING : Status.ENDED;
    }

    public static int highestReachedIndex(CommunityEvent event) {
        List<CommunityEventMilestone> milestones = milestones(event);
        for (int index = milestones.size() - 1; index >= 0; index--) {
            if (Boolean.TRUE.equals(milestones.get(index).getReached())) {
                return index;
            }
        }
        return -1;
    }

    public static List<CommunityEventMilestone> milestones(CommunityEvent event) {
        return event.getMilestones() == null ? List.of() : event.getMilestones();
    }

    public static double currentValue(CommunityEvent event) {
        return event.getCurrentValue() == null ? 0 : event.getCurrentValue();
    }

    public static CommunityEventArt art(CommunityEvent event) {
        return event.getArt() == null ? NO_ART : event.getArt();
    }

    public static String eventUrl(CommunityEvent event) {
        return SiteLinks.SITE_URL + "/events/" + event.getId();
    }

    public static String assetUrl(String asset) {
        if (asset == null || asset.isBlank()) {
            return null;
        }
        if (asset.startsWith("/")) {
            return SiteLinks.SITE_URL + asset;
        }
        return SiteLinks.SITE_URL + "/game-assets/" + asset + ".webp";
    }

    public static Instant instant(OffsetDateTime time) {
        return time == null ? null : time.toInstant();
    }
}
