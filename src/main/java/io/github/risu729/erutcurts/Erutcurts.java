/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import static com.google.common.base.Preconditions.checkNotNull;

import com.google.common.io.MoreFiles;
import io.github.risu729.erutcurts.util.QuietFileUtil;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.security.auth.login.LoginException;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.lingala.zip4j.ZipFile;

public final class Erutcurts {

  public static final String SERVICE_NAME = "Erutcurts";
  public static final String VERSION = "0.9.2";
  public static final Path TEMP_DIR =
      Path.of(System.getProperty("java.io.tmpdir")).resolve(SERVICE_NAME);
  public static final Path VANILLA_PACKS_DIR = TEMP_DIR.resolve("vanilla_packs");
  public static final OffsetDateTime LAST_RESTART = OffsetDateTime.now(ZoneOffset.UTC);

  private static final Path ZIP_VANILLA_PACKS_DIR =
      Path.of("src", "main", "resources", "vanilla_packs");
  private static final String[] PACK_TYPES = {"behavior", "resources"};

  public static void main(String[] args) {

    String botToken = checkNotNull(System.getenv().get("DISCORD_TOKEN"));

    JDA jda;
    var listener = new Listener();
    try {
      jda =
          JDABuilder.createDefault(botToken)
              .enableIntents(GatewayIntent.MESSAGE_CONTENT)
              .setActivity(Activity.playing(Command.HELP.getFullFormCommand().orElseThrow()))
              .addEventListeners(listener)
              .setEnableShutdownHook(
                  false) // disable shutdown hook of jda to define the order of hooks
              .build()
              .awaitReady();
    } catch (LoginException | InterruptedException e) {
      throw new RuntimeException(e);
    }

    Runtime.getRuntime()
        .addShutdownHook(
            new Thread(
                () -> {
                  listener.shutdown();
                  jda.shutdown();
                  QuietFileUtil.delete(TEMP_DIR);
                },
                "Shutdown Hook"));

    try {
      Files.createDirectories(TEMP_DIR);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }

    try (Stream<Path> stream = Files.walk(Path.of("."))) {
      stream.forEach(System.out::println);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }

    try (Stream<Path> stream = Files.list(ZIP_VANILLA_PACKS_DIR)) {
      List<Path> packs =
          stream
              .filter(Files::isRegularFile)
              .filter(p -> MoreFiles.getFileExtension(p).equals("zip"))
              .toList();
      System.out.println("\n\n\n\npacks\n");
      System.out.println(packs); // TEST
      for (String type : PACK_TYPES) {
        Predicate<Path> packTypeFilter =
            p ->
                Pattern.compile(type, Pattern.CASE_INSENSITIVE)
                    .matcher(MoreFiles.getNameWithoutExtension(p))
                    .find();
        Path packPath = packs.stream().filter(packTypeFilter).findFirst().orElseThrow();
        try (var pack = new ZipFile(packPath.toString())) {
          pack.extractAll(VANILLA_PACKS_DIR.resolve(type).toString());
        }
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private Erutcurts() {
    throw new AssertionError();
  }
}
