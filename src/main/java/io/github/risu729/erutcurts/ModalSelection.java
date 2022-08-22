/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkState;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.events.interaction.component.SelectMenuInteractionEvent;
import net.dv8tion.jda.api.interactions.components.Modal;
import net.dv8tion.jda.api.interactions.components.selections.SelectMenu;
import net.dv8tion.jda.api.interactions.components.selections.SelectOption;
import net.dv8tion.jda.api.interactions.components.text.TextInput;
import net.dv8tion.jda.api.interactions.components.text.TextInputStyle;
import net.dv8tion.jda.api.interactions.components.ActionRow;

public enum ModalSelection {
  CONTACT(
      "Contact to Bot Admin.",
      Modal.create("question", "Question")
          .addActionRows(
              ActionRow.of(
                  TextInput.create("description", "Description", TextInputStyle.PARAGRAPH)
                      .setPlaceholder("What is your question?")
                      .build()))
          .build(),
      Modal.create("bugReport", "Bug Report")
          .addActionRows(
              ActionRow.of(
                  TextInput.create("description", "Description", TextInputStyle.PARAGRAPH)
                      .setPlaceholder("Describe the bug.")
                      .build()))
          .build(),
      Modal.create("featureRequest", "Feature Request")
          .addActionRows(
              ActionRow.of(
                  TextInput.create("description", "Description", TextInputStyle.PARAGRAPH)
                      .setPlaceholder("Describe the feature.")
                      .build()))
          .build());

  private final SelectMenu selectMenu;
  private final Map<String, Modal> modals; // key is id of modal (also value of select option)

  ModalSelection(Modal... modals) {
    this(null, modals);
  }

  ModalSelection(String selectMenuPlaceHolder, Modal... modals) {
    this.modals =
        Arrays.stream(modals)
            .collect(Collectors.toUnmodifiableMap(Modal::getId, UnaryOperator.identity()));
    List<SelectOption> options =
        this.modals.values().stream().map(m -> SelectOption.of(m.getTitle(), m.getId())).toList();
    this.selectMenu =
        SelectMenu.create(name()).setPlaceholder(selectMenuPlaceHolder).addOptions(options).build();
  }

  public String getSelectMenuID() {
    return selectMenu.getId();
  }

  public SelectMenu getSelectMenu() {
    return selectMenu;
  }

  public List<Modal> getModals() {
    return List.copyOf(modals.values());
  }

  public void replyModal(SelectMenuInteractionEvent event) {
    checkArgument(event.getComponentId().equals(selectMenu.getId()));
    List<String> values = event.getValues();
    checkState(values.size() == 1);

    String optionValue = values.get(0);
    event.replyModal(modals.get(modals.get(optionValue))).queue();
  }
}
