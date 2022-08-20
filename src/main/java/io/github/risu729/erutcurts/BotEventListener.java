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
    System.out.println("ready");
    AdminCommands.sendInfo(
        String.format(
            "%s is Now Ready!\nJoining Guilds: %s",
            Erutcurts.SERVICE_NAME,
            // using event.getJDA instead of Erutcurts.getJDA because it might have not initialized
            // yet
            event.getJDA().getGuilds().stream().map(Guild::getName).toList()));
  }

  @Override
  public void onGuildJoin(GuildJoinEvent event) {
    AdminCommands.sendInfo("Joined a new Guild!\n" + getGuildBasicInfo(event.getGuild()));
  }

  @Override
  public void onGuildLeave(GuildLeaveEvent event) {
    AdminCommands.sendInfo("Left a Guild.\n" + getGuildBasicInfo(event.getGuild()));
  }

  private String getGuildBasicInfo(Guild guild) {
    return String.format(
        "Name: %s, Owner: %s",
        guild.getName(), guild.retrieveOwner().complete().getUser().getAsTag());
  }
}
