package com.jwebmp.plugins.toastr;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pushes hostile message and title text through the real rendering path and proves that the emitted
 * {@code toastr[...]} call is a single well formed JavaScript statement that decodes back to the original text.
 */
class ToastrFeatureEscapingTest {

    private static final String CALL_PREFIX = "toastr['info']('";

    private static String render(ToastrFeature<?> feature) {
        return feature.renderJavascript().toString();
    }

    /**
     * Returns the statement that follows the options block.
     */
    private static String callStatement(String rendered) {
        int at = rendered.indexOf("toastr['");
        assertTrue(at >= 0, "no toastr call in " + rendered);
        String statement = rendered.substring(at);
        assertTrue(statement.endsWith(";\n"), "statement must end with a semicolon and newline: " + statement);
        return statement;
    }

    /**
     * A minimal JavaScript single quoted string literal reader: starts after the opening quote, decodes escapes, and
     * stops at the first unescaped closing quote.
     */
    private static final class Literal {
        final String value;
        final int end; // index just after the closing quote

        Literal(String source, int start) {
            StringBuilder out = new StringBuilder();
            int i = start;
            while (true) {
                assertTrue(i < source.length(), "unterminated string literal in " + source);
                char c = source.charAt(i++);
                if (c == '\'') {
                    break;
                }
                assertFalse(c == '\n' || c == '\r' || c == 0x2028 || c == 0x2029,
                        "raw line terminator inside string literal: " + source);
                if (c != '\\') {
                    out.append(c);
                    continue;
                }
                char e = source.charAt(i++);
                switch (e) {
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case 't' -> out.append('\t');
                    case 'u' -> {
                        out.append((char) Integer.parseInt(source.substring(i, i + 4), 16));
                        i += 4;
                    }
                    default -> out.append(e); // \\ \' \"
                }
            }
            this.value = out.toString();
            this.end = i;
        }
    }

    private static String decodedMessage(String statement) {
        assertTrue(statement.startsWith(CALL_PREFIX), statement);
        Literal literal = new Literal(statement, CALL_PREFIX.length());
        String rest = statement.substring(literal.end);
        assertTrue(rest.equals(");\n") || rest.startsWith(",'"), "unexpected tail after message: " + rest);
        return literal.value;
    }

    private static String decodedTitle(String statement) {
        Literal message = new Literal(statement, CALL_PREFIX.length());
        String rest = statement.substring(message.end);
        assertTrue(rest.startsWith(",'"), "no title in " + statement);
        Literal title = new Literal(rest, 2);
        assertEquals(");\n", rest.substring(title.end));
        return title.value;
    }

    @Test
    void apostropheInMessageIsEscaped() {
        String rendered = render(new ToastrFeature<>("It's done"));
        assertTrue(rendered.endsWith("toastr['info']('It\\'s done');\n"), rendered);
    }

    @Test
    void apostropheInTitleIsEscaped() {
        String rendered = render(new ToastrFeature<>(ToastrType.Success, "Ged's title", "Message"));
        assertTrue(rendered.endsWith("toastr['success']('Message','Ged\\'s title');\n"), rendered);
    }

    @Test
    void setMessageDoesNotPreEscapeAndRenderingEscapesOnce() {
        ToastrFeature<?> feature = new ToastrFeature<>();
        feature.setMessage("don't");
        assertEquals("don't", feature.getMessage());
        assertTrue(render(feature).endsWith("toastr['info']('don\\'t');\n"));
    }

    @Test
    void backslashesAreEscapedBeforeQuotes() {
        // a trailing backslash must not escape the closing quote of the literal
        String raw = "C:\\temp\\";
        String statement = callStatement(render(new ToastrFeature<>("Path " + raw)));
        assertEquals("Path " + raw, decodedMessage(statement));
        assertTrue(statement.contains("Path C:\\\\temp\\\\'"), statement);

        // a backslash directly followed by an apostrophe must produce backslash-backslash-backslash-apostrophe
        String statement2 = callStatement(render(new ToastrFeature<>("a\\'b")));
        assertEquals("a\\'b", decodedMessage(statement2));
    }

    @Test
    void newlinesAndCarriageReturnsDoNotBreakTheStatement() {
        String raw = "line1\nline2\r\nline3\rend\u2028sep\u2029para";
        String rendered = render(new ToastrFeature<>("Title", raw));
        String statement = callStatement(rendered);
        // the whole call is one physical line apart from the terminating newline
        assertEquals(statement.length() - 1, statement.indexOf('\n'), statement);
        assertFalse(statement.contains("\r"));
        assertTrue(statement.contains("line1\\nline2\\r\\nline3\\rend\\u2028sep\\u2029para"), statement);
        assertEquals(raw, decodedMessage(statement));
    }

    @Test
    void doubleQuotesAreEscapedAndSurviveRoundTrip() {
        String raw = "He said \"hi\" and 'bye'";
        String statement = callStatement(render(new ToastrFeature<>(raw)));
        assertEquals(raw, decodedMessage(statement));
        assertTrue(statement.contains("He said \\\"hi\\\" and \\'bye\\'"), statement);
    }

    @Test
    void scriptClosingSequencesNeverAppearRaw() {
        String raw = "</script><script>alert(1)</script><!-- x -->";
        String rendered = render(new ToastrFeature<>(raw, "</SCRIPT>title"));
        assertFalse(rendered.toLowerCase().contains("</script"), rendered);
        assertFalse(rendered.contains("<!--"), rendered);
        assertFalse(rendered.contains("<script"), rendered);
        String statement = callStatement(rendered);
        assertEquals(raw, decodedTitle(statement));
        assertTrue(statement.contains("\\u003C/script\\u003E"), statement);
    }

    @Test
    void messageAndTitleRoundTripTogether() {
        String message = "It's \"quoted\" \\ back\nslash </script>";
        String title = "Ged's \\ title\r\n";
        String statement = callStatement(render(new ToastrFeature<>(ToastrType.Info, title, message)));
        assertEquals(message, decodedMessage(statement));
        assertEquals(title, decodedTitle(statement));
    }

    @Test
    void controlCharactersAreUnicodeEscaped() {
        assertEquals("a\\u0000b\\u001Fc\\u007F", ToastrFeature.escapeJavaScriptString("a\u0000b\u001Fc\u007F"));
    }

    @Test
    void nullAndEmptyAreSafe() {
        assertEquals("", ToastrFeature.escapeJavaScriptString(null));
        assertEquals("", ToastrFeature.escapeJavaScriptString(""));
        ToastrFeature<?> feature = new ToastrFeature<>();
        assertTrue(render(feature).endsWith("toastr['info']('');\n"));
    }

    @Test
    void plainTextIsUnchanged() {
        assertEquals("Hello World 123 & more", ToastrFeature.escapeJavaScriptString("Hello World 123 & more"));
    }
}
