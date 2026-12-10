# Emoji Tags

Emoji Tags is a Java terminal app that suggests emojis as you type. JLine handles the terminal input and display, and an in-memory H2 database looks up keyword prefixes from a CSV file.

## Build and run

From the repository root, with JDK 21 or later installed:

```sh
./gradlew build copyJars
java -cp 'build/classes/java/main:lib/*' EmojiTerminalCompleter
```

The first build needs internet access to download Gradle and the dependencies. The `copyJars` task puts the runtime dependencies in `lib/`.

Run the Java command directly in a terminal. The interactive JLine interface requires direct terminal access, and `./gradlew run` can interfere with it.

## Use the prompt

1. Type a keyword prefix such as `New` to see matching emojis.
2. Press Tab to cycle forward through the suggestions or Shift+Tab to cycle backward in a terminal that supports it.
3. Press Enter to submit the line with the selected emoji.
4. Press Ctrl+C or Ctrl+D to exit.

## Emoji data

The default file is `data/emojis.csv`, relative to the repository root. It uses UTF-8 with the columns `symbol` and `keywords`. Prefix each searchable keyword with a pipe.

```csv
symbol,keywords
🎄,"|Christmas"
🥳,"|New Year|Celebration"
```

To use a different CSV, pass its path as the first argument:

```sh
java -cp 'build/classes/java/main:lib/*' EmojiTerminalCompleter path/to/emojis.csv
```
