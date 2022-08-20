/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.command;

import static com.google.common.base.Preconditions.checkNotNull;

import io.github.risu729.erutcurts.Erutcurts;
import io.github.risu729.erutcurts.util.QuietFileUtil;
import java.awt.Color;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageChannel;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.PrivateChannel;

public final class AdminCommands {

  private static final String DEBUG_LOG_FILENAME = "debug_log.txt";
  private static final int ATTACH_DEBUG_LOG_FILE_THRESHOLD = 512;

  public static void sendInfo(Object obj) {
    sendInfo(openAdminPrivateChannel(), obj);
  }

  public static void sendInfo(MessageChannel channel, Object obj) {
    checkNotNull(channel);
    channel
        .sendMessageEmbeds(
            new EmbedBuilder()
                .setTitle("Info")
                .setColor(new Color(200, 150, 255)) // pale purple
                .setDescription(String.valueOf(obj))
                .build())
        .queue();
  }

  public static void sendDebugLog(Object obj) {
    sendDebugLog(openAdminPrivateChannel(), obj);
  }

  public static void sendDebugLog(MessageChannel channel, Object obj) {
    checkNotNull(channel);

    var embedBuilder = new EmbedBuilder().setTitle("DEBUG").setColor(Color.BLACK);
    String debugLog = String.valueOf(obj);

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
        debugLog = debugLog.substring(0, MessageEmbed.DESCRIPTION_MAX_LENGTH - 1);
        footer = "This debug log is partially omitted. " + footer;
      }

      channel
          .sendMessageEmbeds(embedBuilder.setDescription(debugLog).setFooter(footer).build())
          .addFile(debugLogPath.toFile())
          .queue();
      QuietFileUtil.delete(tempDir);
    } else {
      channel.sendMessageEmbeds(embedBuilder.setDescription(debugLog).build()).queue();
    }
  }

  private static PrivateChannel openAdminPrivateChannel() {
    return Erutcurts.getJDA().getUserById(Erutcurts.ADMIN_USER_ID).openPrivateChannel().complete();
  }

  private AdminCommands() {
    throw new AssertionError();
  }
}
