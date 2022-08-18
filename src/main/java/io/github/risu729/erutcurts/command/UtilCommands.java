/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.command;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import com.google.common.base.Throwables;
import io.github.risu729.erutcurts.Attachments;
import io.github.risu729.erutcurts.Erutcurts;
import io.github.risu729.erutcurts.TemplateButton;
import io.github.risu729.erutcurts.util.QuietFileUtil;
import java.awt.Color;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.interactions.components.ActionComponent;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.interactions.components.ItemComponent;
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction;
import net.dv8tion.jda.api.requests.restaction.MessageAction;

public final class UtilCommands {

  private static final MessageEmbed HELP_EMBED =
      new EmbedBuilder()
          .setTitle("Help")
          .setColor(Color.LIGHT_GRAY)
          .setDescription("Maybe written later...?")
          .build();
  private static final MessageEmbed INFO_EMBED =
      new EmbedBuilder()
          .setTitle("Info")
          .setColor(Color.BLACK)
          .addField("Version", Erutcurts.VERSION, true)
          .addField(
              "Last Restart",
              Erutcurts.LAST_RESTART.truncatedTo(ChronoUnit.SECONDS).toString(),
              true)
          .build();
  private static final EmbedBuilder ERROR_EMBED_BUILDER =
      new EmbedBuilder().setTitle("ERROR").setColor(Color.RED);

  private static final ActionRow HELP_ACTION_ROW =
      ActionRow.of(TemplateButton.DELETE, TemplateButton.HELP_URL);
  private static final ActionRow INFO_ACTION_ROW = ActionRow.of(TemplateButton.DELETE);
  private static final ActionRow ERROR_ACTION_ROW =
      ActionRow.of(TemplateButton.OK, TemplateButton.DETAIL_ERROR, TemplateButton.HELP);
  private static final ActionRow STACK_TRACE_ACTION_ROW =
      ActionRow.of(TemplateButton.OK, TemplateButton.HELP);

  private static final String STACK_TRACE_FILENAME = "stacktrace";

  private static final String DEBUG_LOG_FILENAME = "debug_log.txt";
  private static final int ATTACH_DEBUG_LOG_FILE_THRESHOLD = 100;

  public static void replyHelp(Message message) {
    checkNotNull(message);
    message
        .replyEmbeds(HELP_EMBED)
        .setActionRows(HELP_ACTION_ROW)
        .mentionRepliedUser(false)
        .queue();
  }

  public static void replyInfo(Message message) {
    checkNotNull(message);

    long time = System.currentTimeMillis();
    message
        .replyEmbeds(INFO_EMBED)
        .setActionRows(INFO_ACTION_ROW)
        .mentionRepliedUser(false)
        .queue(
            m ->
                m.editMessageEmbeds(
                        new EmbedBuilder(INFO_EMBED)
                            .setFooter(
                                String.format("ping: %d ms", System.currentTimeMillis() - time))
                            .build())
                    .queue());
  }

  public static void replyError(Message message, Throwable throwable) {
    checkNotNull(message);
    checkNotNull(throwable);

    Path tempDir = QuietFileUtil.createTempDir();
    Path stackTrace = tempDir.resolve(STACK_TRACE_FILENAME);
    try {
      Files.writeString(stackTrace, Throwables.getStackTraceAsString(throwable));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    message
        .replyEmbeds(
            new EmbedBuilder(ERROR_EMBED_BUILDER).setDescription(throwable.toString()).build())
        .addFile(stackTrace.toFile())
        .setActionRows(ERROR_ACTION_ROW)
        .mentionRepliedUser(false)
        .queue();
    QuietFileUtil.delete(tempDir);
  }

  public static void replyStackTrace(Message message) {
    checkNotNull(message);
    List<Message.Attachment> attachments = message.getAttachments();
    checkArgument(attachments.size() == 1);
    checkArgument(attachments.get(0).getFileName().equals(STACK_TRACE_FILENAME));

    Path tempDir = QuietFileUtil.createTempDir();
    String stackTrace;
    try {
      stackTrace = Files.readString(Attachments.download(attachments.get(0), tempDir));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    message
        .replyEmbeds(new EmbedBuilder(ERROR_EMBED_BUILDER).setDescription(stackTrace).build())
        .setActionRows(STACK_TRACE_ACTION_ROW)
        .mentionRepliedUser(false)
        .queue();
  }

  public static void replyDebugLog(Message message, Object obj) {
    checkNotNull(message);

    var embedBuilder = new EmbedBuilder().setTitle("DEBUG").setColor(Color.BLACK);
    String debugLog = String.valueOf(obj);
    MessageAction messageAction =
        message.replyEmbeds(embedBuilder.setDescription(debugLog).build());

    if (debugLog.length() > ATTACH_DEBUG_LOG_FILE_THRESHOLD) {
      Path tempDir = QuietFileUtil.createTempDir();
      Path debugLogPath = tempDir.resolve(DEBUG_LOG_FILENAME);
      try {
        Files.writeString(debugLogPath, debugLog);
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
      String footer = String.format("See \"%s\" for the full log.", DEBUG_LOG_FILENAME);

      if (debugLog.length() > MessageEmbed.DESCRIPTION_MAX_LENGTH) {
        System.out.println("debug log omitted, " + debugLog.length());
        debugLog = debugLog.substring(0, MessageEmbed.DESCRIPTION_MAX_LENGTH - 100);
        footer = "This debug log is partially omitted. " + footer;
      }

      messageAction =
          message
              .replyEmbeds(embedBuilder.setDescription(debugLog).setFooter(footer).build())
              .addFile(debugLogPath.toFile());
      QuietFileUtil.delete(tempDir);
    }

    messageAction.setActionRows(INFO_ACTION_ROW).mentionRepliedUser(false).queue();
  }

  public static void deleteMessage(Message message) {
    checkNotNull(message);
    Attachments.getSeparatedMessages(message).stream()
        .map(Message::delete)
        .forEach(AuditableRestAction::queue);
  }

  public static void reactCheckMark(Message message) {
    checkNotNull(message);
    message.addReaction(Emoji.fromUnicode("U+2705")).queue(); // white heavy check mark
  }

  public static void disableComponents(Message message, ActionComponent... components) {
    checkNotNull(message);
    checkArgument(components.length > 0);
    checkArgument(Arrays.stream(components).allMatch(Objects::nonNull));

    List<String> componentIDs =
        Arrays.stream(components).map(ActionComponent::getId).distinct().toList();
    UnaryOperator<ItemComponent> disableComponents =
        i ->
            (i instanceof ActionComponent a) && !a.isDisabled() && componentIDs.contains(a.getId())
                ? a.asDisabled()
                : i;
    List<ActionRow> newActionRows =
        message.getActionRows().stream()
            .map(ActionRow::getComponents)
            .map(l -> l.stream().map(disableComponents).toList())
            .map(ActionRow::of)
            .toList();
    message.editMessageComponents(newActionRows).queue();
  }

  private UtilCommands() {
    throw new AssertionError();
  }
}
