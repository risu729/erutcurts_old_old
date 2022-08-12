/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.util;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkArgument;

import java.util.random.RandomGenerator;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.function.IntFunction;
import com.google.common.base.Preconditions;
import java.util.stream.Stream;
import java.util.stream.IntStream;
import java.util.Arrays;
import java.util.List;

public enum RandomID {
  NUM("0-9"),
  ALNUM("0-9a-z");

  public static final int DEFAULT_LENGTH = 6;
  
  private static final String PATTERN_REGEX = "(?<![%1$s])[%1$s]{%2$d}(?![%1$s])"; // %1: charRangeRegex, %2: length
  private static final RandomGenerator RANDOM = RandomGenerator.getDefault();

  private final String charRangeRegex;
  private final List<Integer> codePoints;
  private final Pattern defaultPattern;

  RandomID(String charRangeRegex) {
    this.charRangeRegex = charRangeRegex;
    this.codePoints = charRangeRegexToCodePoints(charRangeRegex);
    this.defaultPattern = getPattern(charRangeRegex, DEFAULT_LENGTH);
  }

  private static List<Integer> charRangeRegexToCodePoints(String charRangeRegex) { // can handle surrogate pairs
    return Pattern.compile("(?<=[^\\-])(?=[^\\-])")
      .splitAsStream(charRangeRegex)
      .map(s -> s.split("-"))
      .map(a -> switch(a.length) { // to array of start and end
        case 1 -> new String[] {a[0], a[0]};
        case 2 -> a;
        default -> throw new IllegalArgumentException("invalid charRangeRegex: " + charRangeRegex);
      })
      .map(a -> Arrays.stream(a)
           .flatMapToInt(String::codePoints)
           .toArray())
      .flatMapToInt(a -> IntStream.rangeClosed(a[0], a[1]))
      .boxed()
      .toList();
  }

  public String get() {
    return get(DEFAULT_LENGTH);
  }

  public String get(int length) {
    checkArgument(length > 0);
    return RANDOM.ints(length, 0, codePoints.size() - 1)
      .map(codePoints::get)
      .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
      .toString();
  }

  public Pattern getPattern() {
    return defaultPattern;
  }

  public Pattern getPattern(int length) {
    return getPattern(this.charRangeRegex, length);
  }

  private static Pattern getPattern(String charRangeRegex, int length) {
    checkArgument(length > 0);
    return Pattern.compile(String.format(PATTERN_REGEX, charRangeRegex, length));
  }
}
