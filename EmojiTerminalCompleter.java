import java.util.ArrayList;
import java.util.List;
import org.jline.keymap.KeyMap;
import org.jline.reader.*;
import org.jline.reader.impl.DefaultParser;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.AttributedString;
import org.jline.utils.InfoCmp.Capability;
import org.jline.utils.Status;

public class EmojiTerminalCompleter {

    private static List<String> currentMatches = List.of();
    private static int matchIndex = -1;
    private static int wordStart = 0;

    public static void main(String[] args) throws Exception {
        String csvFile = args.length > 0 ? List.of(args).getFirst() : "data/emojis.csv";
        System.out.print("Loading database from CSV file " + csvFile + "... ");
        long start = System.currentTimeMillis();

        try (SqlSuggester suggester = new SqlSuggester(csvFile)) {
            System.out.println("Done in " + (System.currentTimeMillis() - start) + " ms.");

            Terminal terminal = TerminalBuilder.builder()
                    .system(true)
                    .build();

            Status status = createStatus(terminal);

            LineReader reader = LineReaderBuilder.builder()
                    .terminal(terminal)
                    .parser(new DefaultParser())
                    .option(LineReader.Option.INSERT_TAB, false)
                    .build();

            // Typing characters: insert normally and refresh suggestions
            reader.getWidgets().put("emoji-insert", () -> {
                reader.callWidget(LineReader.SELF_INSERT);
                refreshMatches(reader, status, suggester);
                return true;
            });

            // Backspace: delete normally and refresh suggestions
            reader.getWidgets().put("emoji-delete", () -> {
                reader.callWidget(LineReader.BACKWARD_DELETE_CHAR);
                refreshMatches(reader, status, suggester);
                return true;
            });

            // Tab: cycle forward through currentMatches at wordStart
            reader.getWidgets().put("emoji-tab-next", () -> {
                if (!currentMatches.isEmpty()) {
                    matchIndex = (matchIndex + 1) % currentMatches.size();
                    // replaceCurrentWord(reader, currentMatches.get(matchIndex));
                    renderStatus(reader, status);
                }
                return true;
            });

            // Shift+Tab: cycle backward through currentMatches
            reader.getWidgets().put("emoji-tab-prev", () -> {
                if (!currentMatches.isEmpty()) {
                    matchIndex = (matchIndex - 1 + currentMatches.size()) % currentMatches.size();
                    // replaceCurrentWord(reader, currentMatches.get(matchIndex));
                    renderStatus(reader, status);
                }
                return true;
            });

            KeyMap<Binding> mainMap = reader.getKeyMaps().get(LineReader.MAIN);
            for (char c = 'a'; c <= 'z'; c++) {
                mainMap.bind(new Reference("emoji-insert"), String.valueOf(c));
            }
            for (char c = 'A'; c <= 'Z'; c++) {
                mainMap.bind(new Reference("emoji-insert"), String.valueOf(c));
            }
            for (char c = '0'; c <= '9'; c++) {
                mainMap.bind(new Reference("emoji-insert"), String.valueOf(c));
            }
            mainMap.bind(new Reference("emoji-delete"), "\u007f");
            mainMap.bind(new Reference("emoji-delete"), "\b");
            mainMap.bind(new Reference("emoji-tab-next"), "\t");
            mainMap.bind(new Reference("emoji-tab-prev"), KeyMap.key(terminal, Capability.key_btab));

            terminal.writer().println("Emoji CLI Ready (" + suggester.getCount() + " tags loaded).");
            terminal.writer().println("Type letters or numbers (e.g., '5' or 'New'). Press Tab to cycle emojis, Enter to submit.\n");
            terminal.flush();

            renderStatus(reader, status);

            while (true) {
			    try {
        			String line = reader.readLine("emoji> ");
        			String selectedEmoji = (matchIndex >= 0 && matchIndex < currentMatches.size())
                		? currentMatches.get(matchIndex)
                		: "";

			        currentMatches = List.of();
        			matchIndex = -1;
        			renderStatus(reader, status);

			        if (!selectedEmoji.isEmpty()) {
            			terminal.writer().println("Submitted: " + line + " -> " + selectedEmoji);
        			} else {
            			terminal.writer().println("Submitted: " + line);
        			}
			        terminal.flush();
    			} catch (UserInterruptException | EndOfFileException e) {
        			break;
    			}
			}

            terminal.close();
        }
    }

    private static void refreshMatches(LineReader reader, Status status, SqlSuggester suggester) {
        String buffer = reader.getBuffer().toString();
        int lastSpace = buffer.lastIndexOf(' ');
        wordStart = (lastSpace == -1) ? 0 : lastSpace + 1;
        String currentWord = buffer.substring(wordStart);

        matchIndex = -1;
        if (currentWord.length() >= 1) {
            currentMatches = suggester.lookup(currentWord, 10);
        } else {
            currentMatches = List.of();
        }
        renderStatus(reader, status);
    }

    private static void replaceCurrentWord(LineReader reader, String replacement) {
        Buffer buf = reader.getBuffer();
        String current = buf.toString();
        String updated = current.substring(0, wordStart) + replacement;
        buf.clear();
        buf.write(updated);
    }

    private static Status createStatus(Terminal terminal) {
        // JLine 3.27.1 tries to close its status display even if initialization failed.
        if (terminal.getWidth() <= 0 || terminal.getWidth() >= 1000
                || terminal.getHeight() <= 0 || terminal.getHeight() >= 1000
                || terminal.getStringCapability(Capability.change_scroll_region) == null
                || terminal.getStringCapability(Capability.save_cursor) == null
                || terminal.getStringCapability(Capability.restore_cursor) == null
                || terminal.getStringCapability(Capability.cursor_address) == null) {
            return null;
        }
        return Status.getStatus(terminal);
    }

    private static void renderStatus(LineReader reader, Status status) {
        if (currentMatches.isEmpty()) {
            if (status != null) {
                status.update(List.of(AttributedString.EMPTY));
            }
            return;
        }
        List<String> display = new ArrayList<>();
        for (int i = 0; i < currentMatches.size(); i++) {
            if (i == matchIndex) {
                display.add("[" + currentMatches.get(i) + "]");
            } else {
                display.add(currentMatches.get(i));
            }
        }
        String suggestions = "Suggestions: " + String.join("  ", display);
        if (status == null) {
            reader.printAbove(suggestions);
        } else {
            status.update(List.of(new AttributedString(suggestions)));
        }
    }
}
