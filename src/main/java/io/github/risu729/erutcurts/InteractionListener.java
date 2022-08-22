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
import io.github.risu729.erutcurts.command.AdminCommands;
import io.github.risu729.erutcurts.command.BehaviorCommands;
import io.github.risu729.erutcurts.command.MessageOperation;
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
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.utils.TimeUtil;
import net.dv8tion.jda.api.events.interaction.component.SelectMenuInteractionEvent;
import net.dv8tion.jda.api.interactions.components.Modal;
import net.dv8tion.jda.api.interactions.components.text.TextInput;
import net.dv8tion.jda.api.interactions.components.text.TextInputStyle;
import com.google.common.collect.MoreCollectors;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;

final class InteractionListener extends ListenerAdapter {

  private static final Duration WAIT_CACHE_DELETION = Duration.ofHours(1);

  private final PackageManager packageManager = new PackageManager();

  private final Map<Long, List<Path>> structureCaches =
      new ConcurrentHashMap<>(); // key is the ID of sent message
  private final ScheduledExecutorService cacheDeleteScheduler = SchedulerUtil.newExitingScheduler();

  @Override
  public void onMessageReceived(MessageReceivedEvent event) {
    try {

      final Message message = event.getMessage();
      final MessageChannel channel = event.getChannel();
      final boolean isPackageMode = packageManager.isPackageMode(event.getChannel());
      final long authorID = message.getAuthor().getIdLong();
      final long selfUserID = event.getJDA().getSelfUser().getIdLong();

      // ignore self messages
      if (authorID == selfUserID) {
        return;
      }

      Optional<Command> commandOptional = Command.fromString(message.getContentRaw());
      // ignore non-command messages when package mode
      if (commandOptional.isEmpty() && isPackageMode) {
        return;
      }
      final Command command = commandOptional.orElse(Command.AUTO_GENERATE);
      if (command.isOnlyAdmin() && authorID != Erutcurts.ADMIN_USER_ID) {
        throw new UnsupportedOperationException(
            "This command is only available for admin: " + command);
      }

      switch (command) {
        case DEBUG -> {
          AdminCommands.sendDebugLog(channel, this);
          try (Stream<Path> stream = Files.walk(Erutcurts.TEMP_DIR)) {
            AdminCommands.sendDebugLog(channel, stream.toList());
          } catch (IOException e) {
            throw new UncheckedIOException(e);
          }
        }

        case SNBT -> {
          Path tempDir = QuietFileUtil.createTempDir();
          Attachments.downloadAll(message, tempDir).stream()
              .map(
                  p -> {
                    try {
                      return NBT.convertToSNBT(p);
                    } catch (IOException e) {
                      throw new UncheckedIOException(e);
                    }
                  })
              .forEach(s -> AdminCommands.sendDebugLog(channel, s));
          QuietFileUtil.delete(tempDir);
        }

        case HELP -> UtilCommands.replyHelp(message);

        case INFO -> UtilCommands.replyInfo(message);

        case PACKAGE, PACKAGE_CONTINUE -> {
          packageManager.enablePackageMode(channel, command == Command.PACKAGE);
          MessageOperation.reactCheckMark(message);
        }

        case CANCEL -> {
          packageManager.disablePackageMode(channel);
          MessageOperation.reactCheckMark(message);
        }

        case GENERATE, AUTO_GENERATE -> {
          TreeSet<Message> targetMessages =
              new TreeSet<>(Comparator.comparing(Message::getTimeCreated));
          targetMessages.add(message);

          Optional<Message> referencedMessage = Optional.empty();
          if (command != Command.AUTO_GENERATE) {
            // add a referenced message
            referencedMessage = Optional.ofNullable(message.getReferencedMessage());
            referencedMessage.ifPresent(targetMessages::add);

            // when package mode is completed with generate command
            if (isPackageMode) {
              targetMessages.addAll(packageManager.getMessagesInPackage(message));
              packageManager.disablePackageMode(channel);
            }
          }

          Path cacheDir = QuietFileUtil.createTempDir();
          List<Path> structures =
              Attachments.downloadAll(targetMessages, cacheDir, MCExtension.MCSTRUCTURE.toString());
          if (structures.isEmpty()) {
            checkState(command == Command.AUTO_GENERATE, "No structure files are found");
            return;
          }

          Message reference;
          if (!isPackageMode && referencedMessage.isEmpty()) {
            reference = message;
          } else {
            // reply to the first message contains structures in target messages
            reference =
                targetMessages.stream()
                    .filter(m -> m.getAuthor().getIdLong() != selfUserID)
                    .filter(
                        m ->
                            m.getAttachments().stream()
                                .map(Message.Attachment::getFileExtension)
                                .anyMatch(MCExtension.MCSTRUCTURE.toString()::equals))
                    .findFirst()
                    .orElseThrow();
          }

          long sentMessage = BehaviorCommands.replyMulti(reference, structures).getIdLong();
          structureCaches.put(sentMessage, structures);
          cacheDeleteScheduler.schedule(
              () -> {
                structureCaches.remove(sentMessage);
                QuietFileUtil.delete(cacheDir);
              },
              WAIT_CACHE_DELETION.toMinutes(),
              TimeUnit.MINUTES);
        }

        default -> throw new UnsupportedOperationException("Unsuppported Command: " + command);
      }
    } catch (RuntimeException | Error e) {
      UtilCommands.replyError(event.getMessage(), e);
      throw e;
    }
  }

  @Override
  public void onButtonInteraction(ButtonInteractionEvent event) {
    try {

      // avoid "This interaction failed"
      event.deferEdit().queue();

      final Message message = event.getMessage();
      final MessageChannel channel = event.getChannel();

      final TemplateButton button = TemplateButton.fromID(event.getComponentId()).orElseThrow();

      switch (button) {
        case HELP -> UtilCommands.replyHelp(message);

        case SINGLE -> {
          if (structureCaches.containsKey(message.getIdLong())) {
            BehaviorCommands.replySingle(message, structureCaches.get(message.getIdLong()));
            return;
          }
          Path cacheDir = QuietFileUtil.createTempDir();
          BehaviorCommands.replySingleFromBehaviors(
              message, Attachments.downloadAll(message, cacheDir, MCExtension.MCPACK.toString()));
          QuietFileUtil.delete(cacheDir);
        }

        case INDEX -> {
          Path cacheDir = QuietFileUtil.createTempDir();
          AddonCommands.replyIndex(
              message, Attachments.downloadAll(message, cacheDir, MCExtension.MCPACK.toString()));
          QuietFileUtil.delete(cacheDir);
        }

        case OK, DELETE -> MessageOperation.deleteMessage(message);

        case OK_LONG_STANDBY -> {
          packageManager.disablePackageMode(channel);
          MessageOperation.deleteMessage(message);
        }

        case DISMISS_LONG_STANDBY -> {
          packageManager.enablePackageMode(channel, false);
          MessageOperation.deleteMessage(message);
        }

        case CONTINUE_RESTART -> {
          // if not yet restarted after the restart alert has sent
          if (TimeUtil.getTimeCreated(message).isAfter(Erutcurts.LAST_RESTART)) {
            throw new UnsupportedOperationException("Continue is not yet available: " + button);
          }
          packageManager.enablePackageMode(channel, false);
          MessageOperation.disableComponents(message, TemplateButton.CONTINUE_RESTART);
        }

        case DETAIL_ERROR -> UtilCommands.replyStackTrace(message);

        default -> throw new UnsupportedOperationException("Unsuppported Button: " + button);
      }
    } catch (RuntimeException | Error e) {
      UtilCommands.replyError(event.getMessage(), e);
      throw e;
    }
  }

  @Override
  public void onSelectMenuInteraction(SelectMenuInteractionEvent event) {
    try {
      if (event.getComponentId().equals(ModalSelection.CONTACT.getSelectMenuID())) {
         ModalSelection.CONTACT.replyModal(event);
      } else {
        throw new UnsupportedOperationException("Unsupported Select Menu: " + event.getComponent());
      }

    } catch (RuntimeException | Error e) {
      UtilCommands.replyError(event.getMessage(), e);
      throw e;
    }
  }

  @Override
  public void onModalInteraction(ModalInteractionEvent event) {
    try {
      // avoid "This interaction failed"
      event.deferEdit().queue();

      AdminCommands.sendInfo(event.getJDA(), event.getValues());
    } catch (RuntimeException | Error e) {
      UtilCommands.replyError(event.getMessage(), e);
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
