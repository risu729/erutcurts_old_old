/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

import com.google.common.collect.MoreCollectors;

import net.dv8tion.jda.api.entities.emoji.EmojiUnion;
import net.dv8tion.jda.api.interactions.components.Component;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import net.dv8tion.jda.api.interactions.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.utils.data.DataObject;

public enum TemplateButton implements Button {
  SINGLE(ButtonStyle.PRIMARY, "Single"),
  INDEX(ButtonStyle.PRIMARY, "Index"),
  DELETE(ButtonStyle.DANGER, "Delete"),
  HELP(ButtonStyle.SECONDARY, "Help"),
  HELP_URL(ButtonStyle.LINK, "https://github.com/risu729/erutcurts/blob/main/README.md", "More"),
  OK(ButtonStyle.SUCCESS, "OK"),
  OK_LONG_STANDBY(ButtonStyle.SUCCESS, "OK"),
  DISMISS_LONG_STANDBY(ButtonStyle.DANGER, "Dismiss"),
  CONTINUE_RESTART(ButtonStyle.SUCCESS, "Continue"),
  DETAIL_ERROR(ButtonStyle.PRIMARY, "Detail");

  public static Optional<TemplateButton> fromButton(Button button) {
    if (button instanceof TemplateButton templateButton) {
      return Optional.of(templateButton);
    }
    return fromID(button == null ? null : button.getId());
  }

  public static Optional<TemplateButton> fromID(String id) {
    return Arrays.stream(TemplateButton.values())
        .filter(b -> b.getStyle() != ButtonStyle.LINK)
        .filter(b -> b.getId().equals(id)) // put id right to avoid NPE
        .collect(MoreCollectors.toOptional());
  }

  private final Button button;

  TemplateButton(ButtonStyle style, String label) {
    this(style, null, label); // cannnot call this.name() here
  }

  TemplateButton(ButtonStyle style, String idOrURL, String label) {
    button = Button.of(style, Objects.requireNonNullElseGet(idOrURL, this::name), label);
  }

  @Override
  public Component.Type getType() {
    return button.getType();
  }

  @Override
  public String getId() {
    return button.getId();
  }

  @Override
  public String getLabel() {
    return button.getLabel();
  }

  @Override
  public ButtonStyle getStyle() {
    return button.getStyle();
  }

  @Override
  public String getUrl() {
    return button.getUrl();
  }

  @Override
  public EmojiUnion getEmoji() {
    return button.getEmoji();
  }

  @Override
  public boolean isDisabled() {
    return button.isDisabled();
  }

  @Override
  public DataObject toData() {
    return button.toData();
  }
}
