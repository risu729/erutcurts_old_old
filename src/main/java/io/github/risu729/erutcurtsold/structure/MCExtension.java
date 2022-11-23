/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurtsold.structure;

import com.google.common.io.MoreFiles;

import java.nio.file.Path;
import java.util.Locale;

import static com.google.common.base.Preconditions.checkNotNull;

public enum MCExtension {
  MCADDON,
  MCFUNCTION,
  MCPACK,
  MCPERF,
  MCSHORTCUT,
  MCSTRUCTURE,
  MCTEMPLATE,
  MACWORLD,
  NBT;

  private final String value;

  MCExtension() {
    this.value = name().toLowerCase(Locale.ENGLISH);
  }

  @Override
  public String toString() {
    return value;
  }

  public String toStringWithPeriod() {
    return '.' + value;
  }

  public boolean extensionEquals(Path p) {
    checkNotNull(p);
    return value.equals(MoreFiles.getFileExtension(p));
  }
}
