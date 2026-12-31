package com.outlasttrialsstats.discordbot.feature.profile.command;

import com.outlasttrialsstats.discordbot.feature.profile.dto.RoleAssignmentResult;
import com.outlasttrialsstats.discordbot.feature.profile.service.RoleAssignmentService;
import com.outlasttrialsstats.discordbot.shared.BotColors;
import com.outlasttrialsstats.discordbot.shared.MessageService;
import com.outlasttrialsstats.discordbot.shared.SiteLinks;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ProfileCommand {

    static final Duration COOLDOWN = Duration.ofMinutes(10);
    static final Duration UNLINKED_COOLDOWN = Duration.ofMinutes(1);

    private final RoleAssignmentService roleAssignmentService;
    private final MessageService messageService;
    private final Clock clock;

    private final Map<String, Instant> availableAtByMember = new ConcurrentHashMap<>();

    @Autowired
    public ProfileCommand(RoleAssignmentService roleAssignmentService, MessageService messageService) {
        this(roleAssignmentService, messageService, Clock.systemUTC());
    }

    ProfileCommand(RoleAssignmentService roleAssignmentService, MessageService messageService, Clock clock) {
        this.roleAssignmentService = roleAssignmentService;
        this.messageService = messageService;
        this.clock = clock;
    }

    public void onProfileUpdate(SlashCommandInteractionEvent event) {
        String guildId = event.getGuild().getId();
        Guild guild = event.getJDA().getGuildById(guildId);

        event.deferReply(true).queue();
        var hook = event.getHook();

        if (!guild.getSelfMember().hasPermission(Permission.MANAGE_ROLES)) {
            hook.editOriginal(messageService.getMessage(guildId, "error.missing_permission.manage_roles")).queue();
            return;
        }

        Instant now = clock.instant();
        availableAtByMember.values().removeIf(availableAt -> !availableAt.isAfter(now));
        String cooldownKey = guildId + ":" + event.getMember().getId();
        Instant availableAt = availableAtByMember.putIfAbsent(cooldownKey, now.plus(UNLINKED_COOLDOWN));
        if (availableAt != null) {
            hook.editOriginal(messageService.getMessage(guildId, "profile.cooldown",
                    String.valueOf(availableAt.getEpochSecond()))).queue();
            return;
        }

        RoleAssignmentResult result = roleAssignmentService.assignRoles(guild, event.getMember());
        if (result.verified()) {
            availableAtByMember.put(cooldownKey, now.plus(COOLDOWN));
        }

        if (result.isLookupFailed()) {
            hook.editOriginal(messageService.getMessage(guildId, "profile.backend_unavailable")).queue();
            return;
        }

        if (!result.verified()) {
            hook.editOriginalEmbeds(onboardingEmbed(guildId))
                    .setComponents(ActionRow.of(Button.link(SiteLinks.LINK_URL,
                            messageService.getMessage(guildId, "profile.onboarding.button"))))
                    .queue();
            return;
        }

        if (result.hasChanges()) {
            String added = result.addedRoles().isEmpty() ? "-" : String.join(", ", result.addedRoles());
            String removed = result.removedRoles().isEmpty() ? "-" : String.join(", ", result.removedRoles());
            hook.editOriginal(messageService.getMessage(guildId, "profile.updated", added, removed)).queue();
        } else {
            hook.editOriginal(messageService.getMessage(guildId, "profile.no_changes")).queue();
        }
    }

    MessageEmbed onboardingEmbed(String guildId) {
        return new EmbedBuilder()
                .setColor(BotColors.BRAND)
                .setTitle(messageService.getMessage(guildId, "profile.onboarding.title"))
                .setDescription(messageService.getMessage(guildId, "profile.onboarding.description"))
                .build();
    }
}
