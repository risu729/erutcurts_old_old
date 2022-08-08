package io.github.risu729.erutcurts.util;

import java.util.random.RandomGenerator;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class RandomIDUtil {

  private static final int DEFAULT_LENGTH = 6;
  private static final String REGEX = "(?<![%1$s])[%1$s]{%2$d}(?![%1$s])";
  private static final RandomGenerator RANDOM = RandomGenerator.getDefault();

  public static String getRandomNum() {
    return getRandomNum(DEFAULT_LENGTH);
  }

  public static String getRandomNum(int length) {
    return RANDOM.ints(length, 0, 9).mapToObj(String::valueOf).collect(Collectors.joining());
  }

  public static String getRandomAlnum() {
    return getRandomAlnum(DEFAULT_LENGTH);
  }

  public static String getRandomAlnum(int length) {
    return RANDOM
        .ints(length, 0, 9 + 26)
        .map(i -> i < 10 ? i + '0' : i - 10 + 'a')
        .mapToObj(Character::toString)
        .collect(Collectors.joining());
  }

  public static Pattern getNumPattern() {
    return getNumPattern(DEFAULT_LENGTH);
  }

  public static Pattern getNumPattern(int length) {
    return getPattern("0-9", length);
  }

  public static Pattern getAlnumPattern() {
    return getAlnumPattern(DEFAULT_LENGTH);
  }

  public static Pattern getAlnumPattern(int length) {
    return getPattern("0-9a-z", length);
  }

  private static Pattern getPattern(String charRange, int length) {
    return Pattern.compile(String.format(REGEX, charRange, length));
  }

  private RandomIDUtil() {
    throw new AssertionError();
  }
}
