/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import io.github.risu729.erutcurts.command.AdminCommands;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.ReadyEvent;
import net.dv8tion.jda.api.events.guild.GuildJoinEvent;
import net.dv8tion.jda.api.events.guild.GuildLeaveEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;

final class BotEventListener extends ListenerAdapter {

  @Override
  public void onReady(ReadyEvent event) {
    AdminCommands.sendInfo(
        event.getJDA(),
        String.format(
            "%s is Now Ready!\nJoining Guilds: %s",
            Erutcurts.SERVICE_NAME,
            event.getJDA().getGuilds().stream().map(Guild::getName).toList()));
  }

  @Override
  public void onGuildJoin(GuildJoinEvent event) {
    AdminCommands.sendInfo(
        event.getJDA(),
        String.format(
            "Joined a new Guild!\nName: %s, Owner: %s",
            event.getGuild().getName(),
            event.getGuild().retrieveOwner().complete().getUser().getAsTag()));
  }

  @Override
  public void onGuildLeave(GuildLeaveEvent event) {
    AdminCommands.sendInfo(
        event.getJDA(),
        String.format(
            "Left a Guild.\nName: %s, Owner: %s",
            event.getGuild().getName(), event.getGuild().getOwner().getUser().getAsTag()));
  }
}
