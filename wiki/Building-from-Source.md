# Building from Source

## Requirements

- JDK 21 to run Gradle. Gradle downloads the other JDKs the targets need (8, 17, 21 and 25).
- Python 3 with Pillow, for the resource scripts.

The 1.12.2 and 1.16.5 ports run Gradle itself on JDK 17, and `universal/` looks for JDK 21. Their
`gradle.properties` files set `org.gradle.java.home` and `org.gradle.java.installations.paths`;
point those at your own installs.

## Layout

| Folder | Contents |
| --- | --- |
| `src/` | The modern mod, shared by every Stonecutter version. |
| `versions/` | Stonecutter's per-version build folders (generated). |
| `common/` | Logic with no Minecraft dependency. Must stay Java 8 compatible. |
| `ports/` | The 1.7.10, 1.12.2 and 1.16.5 ports, each a separate Gradle build. |
| `universal/` | Packs every build into the one release jar. |
| `scripts/` | Resource and TODO generators. |

Modern targets: 1.19.2 Forge; 1.20.1 Forge and Fabric; and 1.20.6, 1.21.1, 1.21.11, 26.1.2 and
26.2 on NeoForge, Forge and Fabric.

## Building the release jar

1. From the repository root, `gradlew build collectJar` builds every modern version and loader.
2. In each of `ports/1.7.10`, `ports/1.12.2`, `ports/1.16.5` and `ports/1.16.5-fabric`, run
   `gradlew build`.
3. From the root, `gradlew -p universal build` packs all of them into the universal jar.

## Resources

Models, blockstates, loot tables, recipes, tags, the language file and every texture are generated:

```
python scripts/gen_resources.py
```

Run it after changing anything it covers; the output is committed. It writes resources for the
ports too.

`TODO.txt` is rebuilt from the Tekkit Classic content list in `scripts/classic_content.txt`:

```
python scripts/gen_todo.py
```

## Running in development

From the root, `gradlew :<version>-<loader>:runClient` or `:runServer`, for example
`gradlew :1.21.1-neoforge:runClient`.

## Version-specific code

Code that differs between Minecraft versions uses Stonecutter comments, for example:

```java
//? if <1.20.6 {
/*entity.setSecondsOnFire(seconds);
*///?} else {
entity.igniteForSeconds(seconds);
//?}
```

The active branch is uncommented for the version currently selected in Stonecutter. Keep both
branches compiling when editing.
