/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.command;

import io.github.risu729.erutcurts.Attachments;
import io.github.risu729.erutcurts.Erutcurts;
import io.github.risu729.erutcurts.TemplateButton;
import io.github.risu729.erutcurts.util.FileUtil;
import java.awt.Color;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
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
    message
        .replyEmbeds(HELP_EMBED)
        .setActionRows(HELP_ACTION_ROW)
        .mentionRepliedUser(false)
        .queue();
  }

  public static void replyInfo(Message message) {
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
    Path tempDir = FileUtil.createTempDir();
    Path stackTrace = tempDir.resolve(Path.of(STACK_TRACE_FILENAME));
    try (var sw = new StringWriter();
        var pw = new PrintWriter(sw)) {
      throwable.printStackTrace(pw);
      pw.flush();
      Files.writeString(stackTrace, sw.toString());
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
    FileUtil.delete(tempDir);
  }

  public static void replyStackTrace(Message message) {
    List<Message.Attachment> attachments = message.getAttachments();
    if (attachments.size() != 1 || !attachments.get(0).getFileName().equals(STACK_TRACE_FILENAME)) {
      throw new IllegalArgumentException(
          "message has several attachments or doesn't have a stacktrace attachment: " + message);
    }
    Path tempDir = FileUtil.createTempDir();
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
    var builder = new EmbedBuilder().setTitle("DEBUG").setColor(Color.BLACK);
    String debugLog = String.valueOf(obj);

    boolean doAttachFile = debugLog.length() > ATTACH_DEBUG_LOG_FILE_THRESHOLD;
    Path tempDir = null;
    Path debugLogPath = null;
    if (doAttachFile) {
      tempDir = FileUtil.createTempDir();
      debugLogPath = tempDir.resolve(Path.of(DEBUG_LOG_FILENAME));
      try {
        Files.writeString(debugLogPath, debugLog);
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }

      builder.setFooter(
          String.format(
              "This debug log might be partially omitted. See \"debug_log.txt\" for the full log.",
              DEBUG_LOG_FILENAME));
    }

    if (debugLog.length() > MessageEmbed.DESCRIPTION_MAX_LENGTH) {
      debugLog = debugLog.substring(0, MessageEmbed.DESCRIPTION_MAX_LENGTH - 1);
    }

    MessageAction messageAction = message.replyEmbeds(builder.setDescription(debugLog).build());
    if (doAttachFile) {
      messageAction.addFile(debugLogPath.toFile());
      FileUtil.delete(tempDir);
    }
    messageAction.setActionRows(INFO_ACTION_ROW).mentionRepliedUser(false).queue();
  }

  public static void deleteMessage(Message message) {
    Attachments.getSeparatedMessages(message).forEach(m -> m.delete().queue());
  }

  public static void reactCheckMark(Message message) {
    message.addReaction(Emoji.fromUnicode("U+2705")).queue(); // white heavy check mark
  }

  public static void disableButtons(Message message, TemplateButton... buttons) {
    final EnumSet<TemplateButton> targetButtons = EnumSet.noneOf(TemplateButton.class);
    targetButtons.addAll(Arrays.asList(buttons));
    List<ActionRow> newActionRows =
        message.getActionRows().stream()
            .map(ActionRow::getComponents)
            .map(List::stream)
            .map(
                s ->
                    s.map(
                        component ->
                            !(component instanceof Button button) || button.isDisabled()
                                ? component
                                : targetButtons.contains(
                                        TemplateButton.fromButton(button).orElseThrow())
                                    ? button.asDisabled()
                                    : button))
            .map(s -> s.collect(Collectors.collectingAndThen(Collectors.toList(), ActionRow::of)))
            .toList();
    message.editMessageComponents(newActionRows).queue();
  }

  private UtilCommands() {
    throw new AssertionError();
  }
}
