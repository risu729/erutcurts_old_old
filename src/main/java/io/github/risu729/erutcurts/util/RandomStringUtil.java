package io.github.risu729.erutcurts.util;

import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

public final class RandomStringUtil {

  private static final int DEFAULT_LENGTH = 6;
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
        .ints(length, 0, 35)
        .map(i -> i < 10 ? i + '0' : i - 10 + 'a')
        .mapToObj(Character::toString)
        .collect(Collectors.joining());
  }

  private RandomStringUtil() {
    throw new AssertionError();
  }
}
