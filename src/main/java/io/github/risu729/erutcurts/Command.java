/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import com.google.common.collect.MoreCollectors;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public enum Command {
  DEBUG(true, true),
  SNBT(true),
  HELP("h"),
  INFO("i"),
  PACKAGE("p"),
  PACKAGE_CONTINUE("packagecon", "pcontinue", "pcon"),
  CANCEL("c"),
  GENERATE("g"),
  AUTO_GENERATE(false);

  private static final String PREFIX = "..";

  public static Optional<Command> fromString(String command) {
    if (command == null || !command.startsWith(PREFIX)) {
      return Optional.empty();
    }
    return Arrays.stream(Command.values())
        .filter(c -> c.getCommands().stream().anyMatch(s -> s.equalsIgnoreCase(command)))
        .collect(MoreCollectors.toOptional());
  }

  private final boolean isOnlyAdmin;
  private final Set<String> commands;

  Command(String... commands) {
    this(false, true, commands);
  }

  Command(boolean includesConstantName, String... commands) {
    this(false, includesConstantName, commands);
  }

  Command(boolean isOnlyAdmin, boolean includesConstantName, String... commands) {
    this.isOnlyAdmin = isOnlyAdmin;
    this.commands =
        Stream.concat(
                Stream.ofNullable(includesConstantName ? this.name().replaceAll("_", "") : null),
                Arrays.stream(commands))
            .distinct()
            .map(s -> s.toLowerCase(Locale.ENGLISH))
            .map(PREFIX::concat)
            .collect(Collectors.toUnmodifiableSet());
  }

  public boolean isOnlyAdmin() {
    return isOnlyAdmin;
  }

  public Set<String> getCommands() {
    return commands;
  }

  public Optional<String> getFullFormCommand() {
    return commands.stream().max(Comparator.comparingInt(String::length));
  }
}
