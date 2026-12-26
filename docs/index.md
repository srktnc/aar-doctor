# AAR Doctor

Find duplicate classes across Android libraries and trace each one to its archive.

[Source](https://github.com/srktnc/aar-doctor) · [Releases](https://github.com/srktnc/aar-doctor/releases) · [Examples](https://github.com/srktnc/aar-doctor/tree/main/examples)

## Quick start

Download `aar-doctor.jar` from the release and run with Java 17 or later.

```sh
java -jar aar-doctor.jar scan Assets/Plugins/Android
```

Example output for two SDKs that bundle the same class

```text
com.example.events.Event
  analytics.aar!classes.jar
  mediation.aar!libs/events.jar
Duplicate classes: 1
```

Exit codes are **0** for clean input, **1** for duplicates and **2** for usage or read errors. The input can be one JAR, one AAR or a directory tree.

## Library API

```java
import io.github.srktnc.AarDoctor;
import java.nio.file.Path;
// In a method that handles IOException
var duplicates = AarDoctor.duplicates(Path.of("plugins"));
```

The scanner indexes class paths in standalone JARs, AAR classes.jar and direct libs/*.jar entries. It skips META-INF and module-info.class. It never executes classes. Each AAR has a 512 MiB nested JAR budget. Each nested JAR is limited to 512 MiB inflated and one million entries.

Point it at libraries used by one build variant. Scanning an entire Gradle cache can report unrelated versions. This is a name inventory, without bytecode validation or Gradle dependency resolution. Use trusted build inputs.

Building requires a JDK 17+ and Bash (Git Bash on Windows).


## Verification

```sh
bash build.sh
```
