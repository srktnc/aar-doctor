import io.github.srktnc.AarDoctor;
import java.io.IOException;
import java.nio.file.Path;

class Scan {
  public static void main(String[] args) throws IOException {
    AarDoctor.duplicates(Path.of(args[0]))
        .forEach((key, locations) -> System.out.println(key + " -> " + locations));
  }
}
