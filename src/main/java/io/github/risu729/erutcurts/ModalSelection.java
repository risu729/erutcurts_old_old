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
import net.dv8tion.jda.api.interactions.components.selections.SelectOption;
import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.funciton.UnaryOperator;

public enum ModalSelection {
  CONTACT("Contact to Bot Admin.", Modal.create("question", "Question").addActionRows(TextInput.create("description", "Description", TextInputStyle.PARAGRAPH).setPlaceHolder("What is your question?").build()).build(),
  Modal.create("bugReport", "Bug Report").addActionRows(TextInput.create("description", "Description", TextInputStyle.PARAGRAPH).setPlaceHolder("Describe the bug.").build()).build(),
  Modal.create("featureRequest", "Feature Request").addActionRows(TextInput.create("description", "Description", TextInputStyle.PARAGRAPH).setPlaceHolder("Describe the feature.").build()).build());

  private final SelectMenu selectMenu;
  private final Map<String, Modal> modals; // key is id of modal, which is also value of select option

  ModalSelection(Modal... modals) {
    this(null, modals);
  }

  ModalSelection(String selectMenuPlaceHolder, Modal... modals) {
    this.modals = Arrays.stream(modals).collect(Collectors.toUnmodifiableMap(Modal::getId, UnaryOperator.identity()));
    List<SelectOption> options = this.modals.values().stream().map(m -> SelectOption.of(m.getTitle(), m.getId())).toList();
    this.selectMenu = SelectMenu.create(name()).setPlaceHolder(selectMenuPlaceHolder).addOptions(options).build();
  }

  public String getSelectMenuID() {
    return selectMenu.getId();
  }

  public SelectMenu getSelectMenu() {
    return selectMenu;
  }

  public List<Modal> getModals() {
    return modals;
  }

  public void replyModal(SelectMenuInteractionEvent event) {
    checkArgument(event.getComponentId().equals(selectMenu.getId()));
    List<String> values = event.getValues();
    checkState(values.size() == 1);

    String optionValue = values.get(0);
    event.reply(modals.get(modals.get(optionValue))).queue();
  }
}