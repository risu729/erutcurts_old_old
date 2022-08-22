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
import java.util.List;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.utils.FileUpload;
import net.dv8tion.jda.api.interactions.components.selections.SelectMenu;
import io.github.risu729.erutcurts.ModalSelection;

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
          .addField("Java Version", Erutcurts.JAVA_VERSION, true)
          .addField("Java Vendor", Erutcurts.JAVA_VENDOR, true)
          .addField("OS", Erutcurts.OS_NAME, true)
          .build();
  private static final EmbedBuilder ERROR_EMBED_BUILDER =
      new EmbedBuilder().setTitle("ERROR").setColor(Color.RED);

  private static final ActionRow HELP_BUTTONS =
      ActionRow.of(TemplateButton.DELETE, TemplateButton.HELP_URL);
  private static final ActionRow INFO_BUTTONS = ActionRow.of(TemplateButton.DELETE);
  private static final ActionRow ERROR_BUTTONS =
      ActionRow.of(TemplateButton.OK, TemplateButton.DETAIL_ERROR, TemplateButton.HELP);
  private static final ActionRow STACK_TRACE_BUTTONS =
      ActionRow.of(TemplateButton.OK, TemplateButton.HELP);

  private static final String STACK_TRACE_FILENAME = "stacktrace";

  public static void replyHelp(Message message) {
    checkNotNull(message);
    message
        .replyEmbeds(HELP_EMBED)
        .setComponents(ModalSelection.CONTACT, HELP_BUTTONS)
        .mentionRepliedUser(false)
        .queue();
  }

  public static void replyInfo(Message message) {
    checkNotNull(message);

    long time = System.currentTimeMillis();
    message
        .replyEmbeds(INFO_EMBED)
        .setComponents(INFO_BUTTONS)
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
        .setFiles(FileUpload.fromData(stackTrace))
        .setComponents(ERROR_BUTTONS)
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
        .setComponents(STACK_TRACE_BUTTONS)
        .mentionRepliedUser(false)
        .queue();
  }

  private UtilCommands() {
    throw new AssertionError();
  }
}
