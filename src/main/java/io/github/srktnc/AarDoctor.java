package io.github.srktnc;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Index ordinary Android runtime classes without loading or extracting them. */
public final class AarDoctor {
  private AarDoctor() {}
  private static final long MAX_NESTED_BYTES = 512L << 20;
  private static final int MAX_ENTRIES = 1_000_000;

  /** Class name to sorted archive locations. AARs contribute classes.jar and libs/*.jar. */
  public static SortedMap<String, List<String>> duplicates(Path input) throws IOException {
    if (!Files.isDirectory(input) && !archive(input))
      throw new IOException("Expected an AAR, JAR or directory: " + input);
    var classes = new TreeMap<String, List<String>>();
    try (var paths = Files.walk(input)) {
      for (var file : paths.filter(AarDoctor::archive).sorted().toList()) {
        String origin = input.equals(file)
            ? file.getFileName().toString()
            : input.relativize(file).toString().replace(File.separatorChar, '/');
        try (var zip = new ZipFile(file.toFile())) {
          var entries = zip.entries();
          boolean aar = origin.toLowerCase(Locale.ROOT).endsWith(".aar");
          long remaining = MAX_NESTED_BYTES;
          while (entries.hasMoreElements()) {
            var e = entries.nextElement();
            String name = e.getName();
            if (!aar)
              add(classes, name, origin);
            else if (name.equals("classes.jar") || name.matches("libs/[^/]+[.]jar")) {
              if (e.getSize() < 0 || e.getSize() > remaining)
                throw new IOException("Nested JAR limit exceeded");
              remaining -= e.getSize();
              try (var raw = new BufferedInputStream(zip.getInputStream(e))) {
                scanJar(raw, origin + "!" + name, classes);
              }
            }
          }
        } catch (IOException ex) {
          throw new IOException(origin + ": " + ex.getMessage(), ex);
        }
      }
    }
    classes.values().removeIf(list -> list.size() < 2);
    classes.values().forEach(Collections::sort);
    return classes;
  }

  private static boolean archive(Path path) {
    String name =
        path.getFileName() == null ? "" : path.getFileName().toString().toLowerCase(Locale.ROOT);
    return (name.endsWith(".jar") || name.endsWith(".aar"))
        && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
  }

  private static void scanJar(
      BufferedInputStream in, String origin, Map<String, List<String>> classes) throws IOException {
    in.mark(4);
    byte[] prefix = in.readNBytes(4);
    in.reset();
    if (Arrays.equals(prefix, new byte[] {'P', 'K', 5, 6}))
      return;
    if (!Arrays.equals(prefix, new byte[] {'P', 'K', 3, 4}))
      throw new IOException("Invalid nested JAR: " + origin);
    try (var jar = new ZipInputStream(in)) {
      byte[] buf = new byte[16384];
      long bytes = 0;
      int entries = 0;
      ZipEntry entry;
      while ((entry = jar.getNextEntry()) != null) {
        if (++entries > MAX_ENTRIES)
          throw new IOException("Too many entries: " + origin);
        add(classes, entry.getName(), origin);
        int n;
        while ((n = jar.read(buf)) != -1) {
          bytes += n;
          if (bytes > MAX_NESTED_BYTES)
            throw new IOException("Inflated size limit exceeded: " + origin);
        }
      }
    }
  }

  private static void add(Map<String, List<String>> classes, String path, String origin) {
    if (!path.endsWith(".class") || path.startsWith("META-INF/")
        || path.equals("module-info.class"))
      return;
    var name = path.substring(0, path.length() - 6).replace('/', '.');
    classes.computeIfAbsent(name, k -> new ArrayList<>()).add(origin);
  }

  public static void main(String[] args) {
    if (args.length != 2 || !args[0].equals("scan")) {
      System.err.println("Usage: java -jar aar-doctor.jar scan <folder|file.aar|file.jar>");
      System.exit(2);
    }
    try {
      var conflicts = duplicates(Path.of(args[1]));
      conflicts.forEach((name, paths) -> {
        System.out.println(name);
        paths.forEach(p -> System.out.println("  " + p));
      });
      System.out.println("Duplicate classes: " + conflicts.size());
      if (!conflicts.isEmpty())
        System.exit(1);
    } catch (IOException | InvalidPathException | UncheckedIOException e) {
      System.err.println(e.getMessage());
      System.exit(2);
    }
  }
}
