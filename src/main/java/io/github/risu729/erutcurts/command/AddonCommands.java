/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.command;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import com.google.common.base.Joiner;
import io.github.risu729.erutcurts.TemplateButton;
import io.github.risu729.erutcurts.structure.addon.StructureAddon;
import java.awt.Color;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Objects;
import java.util.function.Predicate;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.interactions.components.ActionRow;

public final class AddonCommands {

  private static final ActionRow INDEX_BUTTONS =
      ActionRow.of(TemplateButton.DELETE, TemplateButton.HELP);
  private static final Joiner STRUCTURE_NAME_JOINER = Joiner.on("\n");

  public static void replyIndex(Message message, Collection<Path> packs) {
    checkNotNull(message);
    checkArgument(!packs.isEmpty());
    checkArgument(
        packs.stream().allMatch(((Predicate<Path>) Objects::nonNull).and(Files::isRegularFile)));

    var builder = new EmbedBuilder().setTitle("Index").setColor(Color.CYAN);
    for (var p : packs) {
      try (var addon = StructureAddon.fromBehavior(p)) {
        builder.addField(
            addon.getPackName(),
            STRUCTURE_NAME_JOINER.join(addon.getStructureIdentifiers()),
            false);
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }
    message
        .replyEmbeds(builder.build())
        .setComponents(INDEX_BUTTONS)
        .mentionRepliedUser(false)
        .queue();
  }

  private AddonCommands() {
    throw new AssertionError();
  }
}
