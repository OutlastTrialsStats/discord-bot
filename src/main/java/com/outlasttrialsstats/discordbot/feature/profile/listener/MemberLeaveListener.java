package com.outlasttrialsstats.discordbot.feature.profile.listener;

import com.outlasttrialsstats.discordbot.shared.LinkedMembers;
import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MemberLeaveListener extends ListenerAdapter {

    private final LinkedMembers linkedMembers;

    @Override
    public void onGuildMemberRemove(GuildMemberRemoveEvent event) {
        linkedMembers.left(event.getUser().getId());
    }
}
