import io.github.srktnc.AarDoctor;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

class Check {
  static byte[] zip(Map<String, byte[]> files) throws Exception {
    var buf = new ByteArrayOutputStream();
    try (var out = new ZipOutputStream(buf)) {
      for (var f : files.entrySet()) {
        out.putNextEntry(new ZipEntry(f.getKey()));
        out.write(f.getValue());
        out.closeEntry();
      }
    }
    return buf.toByteArray();
  }
  public static void main(String[] args) throws Exception {
    var dir = Files.createTempDirectory("aar-test");
    var a = dir.resolve("plugin.aar");
    var b = dir.resolve("dep.jar");
    try {
      byte[] empty = {};
      var jar = zip(Map.of("a/B.class", empty, "module-info.class", empty,
          "META-INF/versions/9/a/B.class", empty, "res/icon.png", empty));
      Files.write(a, zip(Map.of("classes.jar", jar, "lint.jar", jar)));
      if (!AarDoctor.duplicates(dir).isEmpty())
        throw new AssertionError();
      Files.write(b, jar);
      Files.write(a, zip(Map.of("classes.jar", jar, "libs/local.jar", jar)));
      var found = AarDoctor.duplicates(dir);
      var expected =
          Map.of("a.B", List.of("dep.jar", "plugin.aar!classes.jar", "plugin.aar!libs/local.jar"));
      if (!found.equals(expected))
        throw new AssertionError(found);
      Files.write(a, zip(Map.of("classes.jar", new byte[] {1, 2})));
      try {
        AarDoctor.duplicates(a);
        throw new AssertionError();
      } catch (IOException ok) {
      }
      Files.write(b, empty);
      try {
        AarDoctor.duplicates(b);
        throw new AssertionError();
      } catch (IOException ok) {
      }
    } finally {
      Files.deleteIfExists(a);
      Files.deleteIfExists(b);
      Files.delete(dir);
    }
  }
}
