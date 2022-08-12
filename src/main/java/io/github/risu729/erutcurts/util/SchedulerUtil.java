/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.util;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkArgument;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import com.google.common.util.concurrent.MoreExecutors;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.time.Duration;

public final class SchedulerUtil {

  private static final int DEFAULT_CORE_POOL_SIZE = 1;
  private static final Duration DEFAULT_TERMINATION_TIMEOUT = Duration.ofSeconds(5);


  public static ScheduledExecutorService newExitingScheduler() {
    return newExitingScheduler(DEFAULT_CORE_POOL_SIZE, DEFAULT_TERMINATION_TIMEOUT);
  }

  public static ScheduledExecutorService newExitingScheduler(int corePoolSize) {
    return newExitingScheduler(corePoolSize, DEFAULT_TERMINATION_TIMEOUT);
  }

  public static ScheduledExecutorService newExitingScheduler(Duration terminationTimeout) {
    return newExitingScheduler(DEFAULT_CORE_POOL_SIZE, terminationTimeout);
  }

  public static ScheduledExecutorService newExitingScheduler(int corePoolSize, Duration terminationTimeout) {
    checkArgument(corePoolSize >= 0);
    checkArgument(!terminationTimeout.isNegative());
    return MoreExecutors.getExitingScheduledExecutorService((ScheduledThreadPoolExecutor) Executors.newScheduledThreadPool(corePoolSize), terminationTimeout);
  }

  private SchedulerUtil() {
    throw new AssertionError();
  }
}
