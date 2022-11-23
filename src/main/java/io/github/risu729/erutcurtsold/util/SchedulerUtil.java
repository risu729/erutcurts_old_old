/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurtsold.util;

import com.google.common.util.concurrent.MoreExecutors;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;

import static com.google.common.base.Preconditions.checkArgument;

public final class SchedulerUtil {

  private static final int DEFAULT_CORE_POOL_SIZE = 1;
  private static final Duration DEFAULT_TERMINATION_TIMEOUT = Duration.ofSeconds(5);

  private SchedulerUtil() {
    throw new AssertionError();
  }

  public static ScheduledExecutorService newExitingScheduler() {
    return newExitingScheduler(DEFAULT_CORE_POOL_SIZE, DEFAULT_TERMINATION_TIMEOUT);
  }

  public static ScheduledExecutorService newExitingScheduler(int corePoolSize) {
    return newExitingScheduler(corePoolSize, DEFAULT_TERMINATION_TIMEOUT);
  }

  public static ScheduledExecutorService newExitingScheduler(Duration terminationTimeout) {
    return newExitingScheduler(DEFAULT_CORE_POOL_SIZE, terminationTimeout);
  }

  public static ScheduledExecutorService newExitingScheduler(
      int corePoolSize, Duration terminationTimeout) {
    checkArgument(corePoolSize >= 0);
    checkArgument(!terminationTimeout.isNegative());
    return MoreExecutors.getExitingScheduledExecutorService(
        (ScheduledThreadPoolExecutor) Executors.newScheduledThreadPool(corePoolSize),
        terminationTimeout);
  }
}
