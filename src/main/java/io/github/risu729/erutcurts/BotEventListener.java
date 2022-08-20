/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import static com.google.common.base.Preconditions.checkState;

import com.google.common.base.MoreObjects;
import io.github.risu729.erutcurts.command.AddonCommands;
import io.github.risu729.erutcurts.command.BehaviorCommands;
import io.github.risu729.erutcurts.command.UtilCommands;
import io.github.risu729.erutcurts.structure.MCExtension;
import io.github.risu729.erutcurts.structure.nbt.NBT;
import io.github.risu729.erutcurts.util.QuietFileUtil;
import io.github.risu729.erutcurts.util.SchedulerUtil;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.utils.TimeUtil;
import io.github.risu729.erutcurts.command.MessageOperation;
import io.github.risu729.erutcurts.command.AdminCommands;
import net.dv8tion.jda.api.events.ReadyEvent;
import net.dv8tion.jda.api.events.guild.GuildLeaveEvent;
import net.dv8tion.jda.api.events.guild.GuildJoinEvent;
import net.dv8tion.jda.api.entities.PrivateChannel;

final class BotEventListener extends ListenerAdapter {

  @Override
  public void onReady(ReadyEvent event) {
    AdminCommands.sendInfo(String.format("%s is Now Ready!\nJoining Guilds: %s", Erutcurts.SERVICE_NAME, Erutcurts.getJDA().getGuilds().stream().map(Guild::getName).toList()));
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
    return String.format("Name: %s, Owner: %s", guild.getName(), guild.getOwner().getUser().getAsTag());
  }
}