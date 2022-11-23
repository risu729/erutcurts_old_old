/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurtsold.command;

import io.github.risu729.erutcurtsold.Attachments;
import io.github.risu729.erutcurtsold.TemplateButton;
import io.github.risu729.erutcurtsold.structure.addon.StructureAddon;
import io.github.risu729.erutcurtsold.util.QuietFileUtil;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.interactions.components.ActionRow;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

public final class BehaviorCommands {

  private static final ActionRow MULTI_BUTTONS =
      ActionRow.of(
          TemplateButton.SINGLE, TemplateButton.INDEX, TemplateButton.DELETE, TemplateButton.HELP);
  private static final ActionRow SINGLE_BUTTONS =
      ActionRow.of(TemplateButton.INDEX, TemplateButton.DELETE, TemplateButton.HELP);

  private BehaviorCommands() {
    throw new AssertionError();
  }

  public static Message replyMulti(Message message, Collection<Path> structures) {
    checkNotNull(message);
    checkArgument(!structures.isEmpty());
    checkArgument(
        structures.stream()
            .allMatch(((Predicate<Path>) Objects::nonNull).and(Files::isRegularFile)));

    Path tempDir = QuietFileUtil.createTempDir();
    Path packPath;
    try (var addon = StructureAddon.of(structures)) {
      packPath = addon.generateBehavior(tempDir);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    var result =
        Attachments.replySingleFile(
            message, packPath, structures.size() == 1 ? SINGLE_BUTTONS : MULTI_BUTTONS);
    QuietFileUtil.delete(tempDir);
    return result;
  }

  public static List<Message> replySingleFromBehaviors(Message message, Collection<Path> packs) {
    checkNotNull(message);
    checkArgument(!packs.isEmpty());
    checkArgument(
        packs.stream().allMatch(((Predicate<Path>) Objects::nonNull).and(Files::isRegularFile)));

    List<StructureAddon> list = new LinkedList<>();
    try {
      return packs.stream()
          .map(
              p -> {
                StructureAddon addon;
                try {
                  addon = StructureAddon.fromBehavior(p);
                } catch (IOException e) {
                  throw new UncheckedIOException(e);
                }
                list.add(addon);
                return addon;
              })
          .map(StructureAddon::getStructurePaths)
          .flatMap(Collection::stream)
          .collect(Collectors.collectingAndThen(Collectors.toList(), l -> replySingle(message, l)));
    } finally {
      list.forEach(StructureAddon::close);
    }
  }

  public static List<Message> replySingle(Message message, Collection<Path> structures) {
    checkNotNull(message);
    checkArgument(!structures.isEmpty());
    checkArgument(
        structures.stream()
            .allMatch(((Predicate<Path>) Objects::nonNull).and(Files::isRegularFile)));

    Path tempDir = QuietFileUtil.createTempDir();
    List<Path> packPaths = new LinkedList<>();
    for (var p : structures) {
      try (var addon = StructureAddon.of(p)) {
        packPaths.add(addon.generateBehavior(tempDir));
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }
    var result = Attachments.replyFiles(message, packPaths, SINGLE_BUTTONS);
    QuietFileUtil.delete(tempDir);
    return result;
  }
}
