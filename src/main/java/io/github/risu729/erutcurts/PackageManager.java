/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkArgument;

import com.google.common.base.MoreObjects;
import java.awt.Color;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageChannel;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import io.github.risu729.erutcurts.util.SchedulerUtil;

final class PackageManager {

  private static final List<Duration> PACKAGE_ALERT =
      List.of(Duration.ofHours(3), Duration.ofDays(1));
  private static final Duration WAIT_PACKAGE_MODE_TERMINATION = Duration.ofMinutes(1);

  private static final int HISTORY_LIMIT = 100;
  private static final Predicate<Message> PACKAGE_COMMAND_FILTER =
      m -> Command.fromString(m.getContentRaw()).filter(c -> c == Command.PACKAGE).isPresent();

  private static final MessageEmbed LONG_STANDBY_EMBED =
      new EmbedBuilder()
          .setTitle("Alert")
          .setColor(Color.ORANGE)
          .setDescription(
              """
          Long standby since the Package command.
          If you would like to continue in package mode, press the Dismiss button.
          Otherwise, the package mode terminates automatically in a minute.""")
          .addField(
              "Note",
              """
          The maximum number of messages retrieved by the Generate command is 100, including those that do not contain structure files.
          The former messages will be ignored.""",
              false)
          .build();
  private static final MessageEmbed RESTART_EMBED =
      new EmbedBuilder()
          .setTitle("Alert")
          .setColor(Color.ORANGE)
          .setDescription(
              """
          The package mode will reset in a few seconds due to the restart of the bot.
          If you wish to continue, please press the "Continue" button after a few minutes.""")
          .build();
  private static final ActionRow LONG_STANDBY_ACTION_ROW =
      ActionRow.of(
          TemplateButton.OK_LONG_STANDBY, TemplateButton.DISMISS_LONG_STANDBY, TemplateButton.HELP);
  private static final ActionRow RESTART_ACTION_ROW =
      ActionRow.of(TemplateButton.CONTINUE_RESTART, TemplateButton.DELETE, TemplateButton.HELP);

  // key is the ID of channel
  private final Map<Long, PackageModeChannel> packageModeChannels = new ConcurrentHashMap<>();

  private final ScheduledExecutorService longStandbyAlertScheduler = SchedulerUtil.newExitingScheduler();
  private final ScheduledExecutorService packageModeTerminationScheduler = SchedulerUtil.newExitingScheduler();

  public void enablePackageMode(MessageChannel channel, boolean isFirst) {
    checkNotNull(channel);
    
    disablePackageMode(channel);
    long channelID = channel.getIdLong();
    packageModeChannels.put(channelID, new PackageModeChannel(channel));
    scheduleLongStandbyAlert(channelID, (PACKAGE_ALERT.get(isFirst ? 0 : 1)).toMinutes());
  }

  public void disablePackageMode(MessageChannel channel) {
    checkNotNull(channel);
    Optional.of(packageModeChannels.remove(channel.getIdLong())).ifPresent(PackageModeChannel::cancelAllSchedules);
  }

  public boolean isPackageMode(MessageChannel channel) {
    checkNotNull(channel);
    return packageModeChannels.containsKey(channel.getIdLong());
  }

  private void scheduleLongStandbyAlert(long channelID, long delayInMinute) {
    PackageModeChannel packageModeChannel = packageModeChannels.get(channelID); // must exist
    packageModeChannel.setSchedule(
        PackageModeChannel.ScheduleType.LONG_STANDBY_ALERT,
        longStandbyAlertScheduler.schedule(
            () -> {
              packageModeChannel
                  .getChannel()
                  .sendMessageEmbeds(LONG_STANDBY_EMBED)
                  .setActionRows(LONG_STANDBY_ACTION_ROW)
                  .mentionRepliedUser(false)
                  .queue();
              packageModeChannel.setSchedule(
                  PackageModeChannel.ScheduleType.PACKAGE_MODE_TERMINATION,
                  packageModeTerminationScheduler.schedule(
                      () -> disablePackageMode(packageModeChannel.getChannel()),
                      WAIT_PACKAGE_MODE_TERMINATION.toMinutes(),
                      TimeUnit.MINUTES));
            },
            delayInMinute,
            TimeUnit.MINUTES));
  }

  public List<Message> getMessagesInPackage(Message message) {
    checkNotNull(message);
    
    List<Message> history; // sorted starting from newest to oldest
    try {
      history =
          message
              .getChannel()
              .getHistoryBefore(message, HISTORY_LIMIT)
              .submit()
              .get()
              .getRetrievedHistory();
    } catch (ExecutionException | InterruptedException e) {
      throw new IllegalStateException(e);
    }

    Optional<Message> firstPackageCommand =
        history.stream().filter(PACKAGE_COMMAND_FILTER).findFirst();
    if (firstPackageCommand.isEmpty()) {
      return history;
    } else {
      return Stream.concat(
              history.stream().takeWhile(Predicate.not(PACKAGE_COMMAND_FILTER)),
              firstPackageCommand.stream())
          .toList();
    }
  }

  public void shutdown() {
    packageModeChannels.values().stream()
        .map(PackageModeChannel::getChannel)
        .forEach(
            c ->
                c.sendMessageEmbeds(RESTART_EMBED)
                    .setActionRows(RESTART_ACTION_ROW)
                    .mentionRepliedUser(false)
                    .complete());
  }

  @Override
  public String toString() {
    return MoreObjects.toStringHelper(this)
        .add("packageModeChannels", packageModeChannels)
        .add("longStandbyAlertScheduler", longStandbyAlertScheduler)
        .add("packageModeTerminationScheduler", packageModeTerminationScheduler)
        .toString();
  }
}
