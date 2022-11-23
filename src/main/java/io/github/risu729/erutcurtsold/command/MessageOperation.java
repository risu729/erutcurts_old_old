/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurtsold.command;

import io.github.risu729.erutcurtsold.Attachments;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.interactions.components.ActionComponent;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.interactions.components.ItemComponent;
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

public final class MessageOperation {

  private MessageOperation() {
    throw new AssertionError();
  }

  public static void deleteMessage(Message message) {
    checkNotNull(message);
    // delete all separated messages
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
}
