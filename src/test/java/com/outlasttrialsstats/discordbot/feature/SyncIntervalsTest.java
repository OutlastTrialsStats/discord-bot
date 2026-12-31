package com.outlasttrialsstats.discordbot.feature;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.outlasttrialsstats.discordbot.feature.leaderboard.LeaderboardScheduler;
import com.outlasttrialsstats.discordbot.feature.leaderboard.service.LeaderboardService;
import com.outlasttrialsstats.discordbot.feature.profile.NewLinkScheduler;
import com.outlasttrialsstats.discordbot.feature.profile.RoleSyncScheduler;
import com.outlasttrialsstats.discordbot.feature.profile.service.GuildMemberLoader;
import com.outlasttrialsstats.discordbot.feature.profile.service.GuildSyncService;
import com.outlasttrialsstats.discordbot.feature.profile.service.RoleAssignmentService;
import com.outlasttrialsstats.discordbot.shared.LinkedMembers;
import com.outlasttrialsstats.discordbot.shared.TOTStatsApiClient;
import java.time.Duration;
import java.util.List;
import net.dv8tion.jda.api.JDA;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.scheduling.config.IntervalTask;

class SyncIntervalsTest {

    @EnableScheduling
    static class Scheduling {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(Scheduling.class, RoleSyncScheduler.class, LeaderboardScheduler.class,
                    NewLinkScheduler.class)
            .withBean(JDA.class, () -> mock(JDA.class))
            .withBean(GuildMemberLoader.class, () -> mock(GuildMemberLoader.class))
            .withBean(GuildSyncService.class, () -> mock(GuildSyncService.class))
            .withBean(LeaderboardService.class, () -> mock(LeaderboardService.class))
            .withBean(TOTStatsApiClient.class, () -> mock(TOTStatsApiClient.class))
            .withBean(RoleAssignmentService.class, () -> mock(RoleAssignmentService.class))
            .withBean(LinkedMembers.class);

    @Test
    void theDefaultsFitAFreeKey() {
        runner.run(context -> {
            assertThat(context).hasNotFailed().doesNotHaveBean(NewLinkScheduler.class);
            assertThat(intervals(context)).containsExactlyInAnyOrder(Duration.ofHours(12), Duration.ofHours(6));
        });
    }

    @Test
    void theIntervalsCanBeChanged() {
        runner.withPropertyValues("ROLE_SYNC_INTERVAL=1h", "LEADERBOARD_INTERVAL=30m", "NEW_LINK_INTERVAL=5m")
                .run(context -> assertThat(intervals(context)).containsExactlyInAnyOrder(
                        Duration.ofHours(1), Duration.ofMinutes(30), Duration.ofMinutes(5)));
    }

    private static List<Duration> intervals(ApplicationContext context) {
        return context.getBean(ScheduledAnnotationBeanPostProcessor.class).getScheduledTasks().stream()
                .map(task -> ((IntervalTask) task.getTask()).getIntervalDuration())
                .toList();
    }
}
