/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Set;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.stream.Collectors;
import java.util.EnumMap;

public enum Command {
  DEBUG(true), // TODO: delete these
  NBT(true),
  HELP("h"),
  INFO("i"),
  PACKAGE("p"),
  PACKAGE_CONTINUE("packagecon", "pcontinue", "pcon"),
  CANCEL("c"),
  GENERATE("g"),
  AUTO_GENERATE(false);

  private static final String PREFIX = "..";

  public static Optional<Command> fromString(String command) {
    return Arrays.stream(Command.values())
        .filter(c -> c.getCommands().stream().anyMatch(command::equalsIgnoreCase))
        .findFirst();
  }

  private final Set<String> commands;
  private Optional<String> fullFormCommand;

  Command(boolean doIncludeIdentifier) {
    this(doIncludeIdentifier, new String[0]);
  }

  Command(String... commands) {
    this(true, commands);
  }

  Command(boolean doIncludeIdentifier, String... commands) {
    this.commands =
        Stream.concat(
                Stream.ofNullable(doIncludeIdentifier ? this.toString().replace("_", "") : null),
                Arrays.stream(commands))
            .distinct()
            .map(s -> s.toLowerCase(Locale.ENGLISH))
            .map(s -> PREFIX + s)
            .collect(Collectors.toUnmodifiableSet());
  }

  public Set<String> getCommands() {
    return commands;
  }

  public Optional<String> getFullFormCommand() {
    if (fullFormCommand == null) {
      fullFormCommand = commands.stream().sorted(Comparator.comparingInt(String::length).reversed()).findFirst();
    }
    return fullFormCommand;
  }
}
