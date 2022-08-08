/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import com.google.common.base.MoreObjects;
import com.google.common.util.concurrent.MoreExecutors;
import io.github.risu729.erutcurts.command.AddonCommands;
import io.github.risu729.erutcurts.command.BehaviorCommands;
import io.github.risu729.erutcurts.command.UtilCommands;
import io.github.risu729.erutcurts.structure.MCExtension;
import io.github.risu729.erutcurts.util.FileUtil;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.utils.TimeUtil;

final class Listener extends ListenerAdapter {

  private static final Duration WAIT_CACHE_DELETION = Duration.ofHours(1);

  private final PackageManager packageManager = new PackageManager();

  // key is the ID of sent message
  private final Map<Long, List<Path>> structureCaches = new ConcurrentHashMap<>();
  private final ScheduledExecutorService cacheDeleteScheduler =
      MoreExecutors.getExitingScheduledExecutorService(new ScheduledThreadPoolExecutor(5));

  @Override
  public void onMessageReceived(MessageReceivedEvent event) {

    final Message message = event.getMessage();
    final MessageChannel channel = event.getChannel();
    final boolean isPackageMode = packageManager.isPackageMode(event.getChannel());

    // ignore self messages
    if (message.getAuthor().getIdLong() == message.getJDA().getSelfUser().getIdLong()) {
      return;
    }

    Optional<Command> commandOptional = Command.fromString(message.getContentRaw());
    if (commandOptional.isEmpty() && isPackageMode) {
      return;
    }
    final Command command = commandOptional.orElse(Command.AUTO_GENERATE);

    try {
      switch (command) {
        case DEBUG -> {
          UtilCommands.replyDebugLog(message, this);
          UtilCommands.replyDebugLog(
              message, message.getJDA().getGuilds().stream().map(Guild::getName).toList());
        }

        case HELP -> UtilCommands.replyHelp(message);

        case INFO -> UtilCommands.replyInfo(message);

        case PACKAGE, PACKAGE_CONTINUE -> {
          packageManager.enablePackageMode(channel, command == Command.PACKAGE);
          UtilCommands.reactCheckMark(message);
        }

        case CANCEL -> {
          packageManager.disablePackageMode(channel);
          UtilCommands.reactCheckMark(message);
        }

        case GENERATE, AUTO_GENERATE -> {
          TreeSet<Message> targetMessages =
              new TreeSet<>(Comparator.comparing(Message::getTimeCreated));
          targetMessages.add(message);

          // add a referenced message
          Message referencedMessage = message.getReferencedMessage();
          if (referencedMessage != null) {
            targetMessages.add(referencedMessage);
          }

          if (isPackageMode) {
            targetMessages.addAll(packageManager.getMessagesInPackage(message));
            packageManager.disablePackageMode(channel);
          }

          Path cacheDir = FileUtil.createTempDir();
          List<Path> structures =
              Attachments.downloadAll(targetMessages, cacheDir, MCExtension.MCSTRUCTURE.toString());
          if (structures.isEmpty()) {
            if (command != Command.AUTO_GENERATE) {
              throw new IllegalArgumentException("No structure files are found");
            }
            return;
          }

          Message reference;
          if (!isPackageMode && referencedMessage == null) {
            reference = message;
          } else {
            // reply to the first message contains structures in target messages
            reference =
                targetMessages.stream()
                    .filter(m -> !m.getAuthor().isBot())
                    .filter(
                        m ->
                            m.getAttachments().stream()
                                .map(Message.Attachment::getFileExtension)
                                .anyMatch(MCExtension.MCSTRUCTURE.toString()::equalsIgnoreCase))
                    .findFirst()
                    .orElseThrow();
          }

          long sentMessage = BehaviorCommands.replyMulti(reference, structures).getIdLong();
          structureCaches.put(sentMessage, structures);
          cacheDeleteScheduler.schedule(
              () -> {
                structureCaches.remove(sentMessage);
                FileUtil.delete(cacheDir);
              },
              WAIT_CACHE_DELETION.toMinutes(),
              TimeUnit.MINUTES);
        }

        default -> throw new UnsupportedOperationException("Unsuppported Command: " + command);
      }
    } catch (RuntimeException | Error e) {
      UtilCommands.replyError(message, e);
      throw e;
    }
  }

  @Override
  public void onButtonInteraction(ButtonInteractionEvent event) {

    // avoid "This interaction failed"
    event.deferEdit().queue();

    final Message message = event.getMessage();
    final MessageChannel channel = event.getChannel();

    final TemplateButton button = TemplateButton.fromID(event.getComponentId()).orElseThrow();

    try {
      switch (button) {
        case HELP -> UtilCommands.replyHelp(message);

        case SINGLE -> {
          if (structureCaches.containsKey(message.getIdLong())) {
            BehaviorCommands.replySingle(message, structureCaches.get(message.getIdLong()));
            return;
          }
          Path cacheDir = FileUtil.createTempDir();
          BehaviorCommands.replySingleFromBehaviors(
              message, Attachments.downloadAll(message, cacheDir, MCExtension.MCPACK.toString()));
          FileUtil.delete(cacheDir);
        }

        case INDEX -> {
          Path cacheDir = FileUtil.createTempDir();
          AddonCommands.replyIndex(
              message, Attachments.downloadAll(message, cacheDir, MCExtension.MCPACK.toString()));
          FileUtil.delete(cacheDir);
        }

        case OK, DELETE -> UtilCommands.deleteMessage(message);

        case OK_LONG_STANDBY -> {
          packageManager.disablePackageMode(channel);
          UtilCommands.deleteMessage(message);
        }

        case DISMISS_LONG_STANDBY -> {
          packageManager.enablePackageMode(channel, false);
          UtilCommands.deleteMessage(message);
        }

        case CONTINUE_RESTART -> {
          // if not yet restarted after the restart alert has sent
          if (TimeUtil.getTimeCreated(message).isAfter(Erutcurts.LAST_RESTART)) {
            throw new UnsupportedOperationException("Continue is not yet available: " + button);
          }
          packageManager.enablePackageMode(channel, false);
          UtilCommands.disableComponents(message, TemplateButton.CONTINUE_RESTART);
        }

        case DETAIL_ERROR -> UtilCommands.replyStackTrace(message);

        default -> throw new UnsupportedOperationException("Unsuppported Button: " + button);
      }
    } catch (RuntimeException e) {
      UtilCommands.replyError(message, e);
      throw e;
    }
  }

  public void shutdown() {
    packageManager.shutdown();
  }

  @Override
  public String toString() {
    return MoreObjects.toStringHelper(this)
        .add("packageManager", packageManager)
        .add("structureCaches", structureCaches)
        .add("cacheDeleteScheduler", cacheDeleteScheduler)
        .toString();
  }
}
