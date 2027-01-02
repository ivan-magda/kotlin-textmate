import com.google.gson.Gson;
import dev.textmate.grammar.TextMateGrammar;
import dev.textmate.grammar.raw.GrammarReader;
import dev.textmate.theme.ThemeReader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

class LoaderCheck {
    public static void main(String[] args) throws Exception {
        var gson = new Properties();
        try (var stream = Gson.class.getResourceAsStream("/META-INF/maven/com.google.code.gson/gson/pom.properties")) {
            gson.load(stream);
        }
        System.out.printf("java.version=%s Core=%s Gson=%s %s %s%n", System.getProperty("java.version"),
                TextMateGrammar.VERSION, gson.getProperty("version"), args[0], args[1]);
        if (Runtime.version().feature() != 27) throw new IllegalStateException("Expected JDK 27");

        var expected = switch (args[1]) {
            case "minimal" -> "dev.textmate.grammar.raw.RawGrammar.scopeName";
            case "javascript" -> "dev.textmate.grammar.raw.RawGrammar.name";
            case "plist" -> "dev.textmate.grammar.raw.RawGrammar.fileTypes";
            case "theme" -> "dev.textmate.theme.RawTheme.name";
            default -> throw new IllegalArgumentException(args[1]);
        };
        boolean strict = args[0].equals("deny");
        try {
            verify(args[1], Path.of(args[2]));
        } catch (RuntimeException failure) {
            // Check the cause and field identity, independently of any warning on stderr.
            if (!strict || !(failure.getCause() instanceof IllegalAccessException cause)
                    || !cause.getMessage().contains("final field " + expected)) throw failure;
            failure.printStackTrace(System.out);
            System.out.println("KNOWN final-field denial " + expected);
            return;
        }
        if (strict) throw new AssertionError("Strict load now succeeds. Review the recorded result.");
        System.out.println("OK parsed values");
    }

    private static void verify(String input, Path syntaxes) throws Exception {
        var reader = GrammarReader.INSTANCE;
        boolean valid = switch (input) {
            case "minimal" -> {
                var grammar = reader.readGrammar("""
                        {"scopeName":"source.test","patterns":[{"match":"ok","name":"keyword.test"}]}
                        """);
                var rule = grammar.getPatterns().getFirst();
                yield "source.test".equals(grammar.getScopeName()) && "ok".equals(rule.getMatch())
                        && "keyword.test".equals(rule.getName());
            }
            case "javascript" -> {
                var grammar = reader.readGrammar(Files.readString(syntaxes.resolve("JavaScript.tmLanguage.json")));
                var capture = grammar.getRepository().get("shebang").getCaptures().get("1");
                yield "source.js".equals(grammar.getScopeName()) && "JavaScript (with React support)".equals(grammar.getName())
                        && "punctuation.definition.comment.js".equals(capture.getName());
            }
            case "plist" -> {
                var file = syntaxes.resolve("Regular Expressions (JavaScript).tmLanguage");
                var grammar = reader.readGrammarFromPlist(Files.readString(file));
                yield "source.js.regexp".equals(grammar.getScopeName()) && grammar.getFileTypes().isEmpty()
                        && "#regexp".equals(grammar.getPatterns().getFirst().getInclude());
            }
            case "theme" -> {
                try (var stream = Files.newInputStream(Path.of("shared-assets/themes/dark_vs.json"))) {
                    var theme = ThemeReader.INSTANCE.readTheme(stream);
                    yield "Dark (Visual Studio)".equals(theme.getName())
                            && theme.match(List.of("comment")).getForeground() == 0xFF6A9955L;
                }
            }
            default -> throw new IllegalArgumentException(input);
        };
        if (!valid) throw new AssertionError("Wrong parsed values for " + input);
    }
}
