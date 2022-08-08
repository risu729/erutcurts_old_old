/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import com.google.common.base.Predicates;
import io.github.risu729.erutcurts.util.RandomIDUtil;
import java.awt.Color;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Predicate;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.requests.restaction.MessageAction;
import net.dv8tion.jda.api.utils.FileProxy;

public final class Attachments {

  private static final EmbedBuilder COUNT_EMBED_BUILDER = new EmbedBuilder().setColor(Color.CYAN);

  public static List<Path> downloadAll(Message message, Path directory) {
    return downloadAll(List.of(message), directory);
  }

  public static List<Path> downloadAll(Collection<Message> messages, Path directory) {
    return downloadAll(messages, directory, Predicates.alwaysTrue());
  }

  public static List<Path> downloadAll(Message message, Path directory, String... extensions) {
    return downloadAll(List.of(message), directory, List.of(extensions));
  }

  public static List<Path> downloadAll(
      Message message, Path directory, Collection<String> extensions) {
    return downloadAll(List.of(message), directory, extensions);
  }

  public static List<Path> downloadAll(
      Collection<Message> messages, Path directory, String... extensions) {
    return downloadAll(messages, directory, List.of(extensions));
  }

  public static List<Path> downloadAll(
      Collection<Message> messages, Path directory, Collection<String> extensions) {
    return downloadAll(
        messages,
        directory,
        a -> extensions.stream().anyMatch(e -> e.equalsIgnoreCase(a.getFileExtension())));
  }

  public static List<Path> downloadAll(
      Collection<Message> messages, Path directory, Predicate<Message.Attachment> filter) {
    return messages.stream()
        .map(Attachments::getSeparatedMessages)
        .flatMap(List::stream)
        .map(Message::getAttachments)
        .flatMap(List::stream)
        .filter(filter)
        .collect(Collectors.collectingAndThen(Collectors.toList(), l -> download(l, directory)));
  }

  public static Path download(Message.Attachment attachment, Path directory) {
    return download(List.of(attachment), directory).get(0);
  }

  public static List<Path> download(Collection<Message.Attachment> attachments, Path directory) {
    if (!Files.isDirectory(directory)) {
      throw new IllegalArgumentException("path is not a directory: " + directory);
    }
    return attachments.stream()
        .map(
            a -> {
              try {
                return new FileProxy(a.getUrl())
                    .downloadToPath(directory.resolve(a.getFileName()))
                    .get();
              } catch (ExecutionException | InterruptedException e) {
                throw new RuntimeException(e);
              }
            })
        .toList();
  }

  public static Message replySingleFile(Message message, Path file, ActionRow actionRow) {
    return replyFiles(message, List.of(file), actionRow).get(0);
  }

  public static List<Message> replyFiles(Message message, List<Path> files, ActionRow actionRow) {
    if (files.isEmpty()) {
      throw new IllegalArgumentException("files list is empty: " + files);
    }

    final long maxFileSize = message.getJDA().getSelfUser().getAllowedFileSize();
    List<Integer> separationIndex =
        new LinkedList<>(); // indexes of until, inclusive, of each separated files
    int fileCount = 0;
    long totalFileSize = 0L;

    for (int index = 0, fileAmount = files.size(); index < fileAmount; index++) {
      long fileSize;
      try {
        fileSize = Files.size(files.get(index));
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
      if (fileSize > maxFileSize) {
        throw new IllegalArgumentException(
            String.format(
                "File size exceeds the allowed size (%.2f MiB): %.2f MiB",
                (double) maxFileSize / 1024 / 1024, (double) fileSize / 1024 / 1024));
      }
      if (fileCount + 1 > Message.MAX_FILE_AMOUNT || totalFileSize + fileSize >= maxFileSize) {
        separationIndex.add(index);
        fileCount = 0;
        totalFileSize = 0L;
      }
      fileCount++;
      totalFileSize += fileSize;
      if (index >= fileAmount - 1) { // finally
        separationIndex.add(fileAmount);
      }
    }

    String id = RandomIDUtil.getRandomAlnum();
    int messageAmount = separationIndex.size();
    List<Message> sentMessages = new ArrayList<>();
    for (int i = 0; i < messageAmount; i++) {
      int fromIndex = i <= 0 ? 0 : separationIndex.get(i - 1);
      int untilIndex = separationIndex.get(i);
      String count =
          fromIndex + 1 == untilIndex
              ? String.format("%d / %d", fromIndex + 1, files.size())
              : String.format("%d ~ %d / %d", fromIndex + 1, untilIndex, files.size());
      MessageAction messageAction =
          (sentMessages.isEmpty() ? message : sentMessages.get(sentMessages.size() - 1))
              .replyEmbeds(
                  new EmbedBuilder(COUNT_EMBED_BUILDER).setTitle(count).setFooter(id).build())
              .mentionRepliedUser(false);
      if (messageAmount == 1) {
        messageAction.setEmbeds(Collections.emptyList());
      }
      if (i == messageAmount - 1) { // finally
        messageAction.setActionRows(actionRow);
      }
      for (Path p : files.subList(fromIndex, untilIndex)) {
        messageAction.addFile(p.toFile());
      }
      sentMessages.add(messageAction.complete());
    }
    return sentMessages;
  }

  public static List<Message> getSeparatedMessages(Message message) {
    long selfUserID = message.getJDA().getSelfUser().getIdLong();
    if (message.getAuthor().getIdLong() != selfUserID) {
      return List.of(message);
    }
    Optional<String> id = getID(message);
    if (id.isEmpty()) {
      return List.of(message);
    }
    return Stream.iterate(
            message,
            m -> m != null && m.getAuthor().getIdLong() == selfUserID && getID(m).equals(id),
            m -> m.getMessageReference().resolve().complete())
        .toList();
  }

  private static Optional<String> getID(Message message) {
    Pattern idPattern = RandomIDUtil.getAlnumPattern();
    List<String> id =
        message.getEmbeds().stream()
            .map(MessageEmbed::getFooter)
            .filter(Objects::nonNull)
            .map(MessageEmbed.Footer::getText)
            .filter(Objects::nonNull)
            .map(idPattern::matcher)
            .flatMap(Matcher::results)
            .map(MatchResult::group)
            .toList();
    return switch (id.size()) {
      case 0 -> Optional.empty();
      case 1 -> Optional.of(id.get(0));
      default -> throw new IllegalStateException("message contains several IDs in footer: " + id);
    };
  }

  private Attachments() {
    throw new AssertionError();
  }
}
