package com.jwebmp.plugins.toastr;

import com.jwebmp.core.Feature;

import static com.guicedee.modules.services.jsonrepresentation.json.StaticStrings.STRING_CLOSING_BRACKET_SEMICOLON;
import static com.guicedee.modules.services.jsonrepresentation.json.StaticStrings.STRING_SINGLE_QUOTES;

/**
 * Creates toast messages
 *
 * @author GedMarc
 * @since 09 Jun 2017
 */
public class ToastrFeature<J extends ToastrFeature<J>> extends Feature<J, ToastrOptions<?>, J> {

    /**
     * The type of the toastr
     */
    private ToastrType type;
    /**
     * The title of the toast
     */
    private String title;
    /**
     * The message of the toast
     */
    private String message;

    /**
     * Constructs with a given message
     *
     * @param message
     */
    public ToastrFeature(String message) {
        this();
        this.message = message;
    }

    /*
     * Constructs a new ToastrFeature
     */
    public ToastrFeature() {
        super("ToastrFeature");
        // Nothing needed
    }

    /**
     * Constructs a new feature with title and message
     *
     * @param title
     * @param message
     */
    public ToastrFeature(String title, String message) {
        this();
        this.title = title;
        this.message = message;
    }

    /**
     * Constructs a complete feature
     *
     * @param type
     * @param title
     * @param message
     */
    public ToastrFeature(ToastrType type, String title, String message) {
        this();
        this.type = type;
        this.title = title;
        this.message = message;
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        return false;
    }

    /**
     * Returns the options
     *
     * @return
     */
    @Override
    public ToastrOptions getOptions() {
        if (super.getOptions() == null) {
            setOptions(new ToastrOptions());
        }
        return super.getOptions();
    }

    @Override
    protected void assignFunctionsToComponent() {
        addQuery("toastr.options = " + getOptions() + ";");
        addQuery("toastr['" + getType()
                + "']('"
                + escapeJavaScriptString(getMessage())
                + STRING_SINGLE_QUOTES
                + (getTitle() == null ? "" : ",'" + escapeJavaScriptString(getTitle()) + STRING_SINGLE_QUOTES)
                + STRING_CLOSING_BRACKET_SEMICOLON);
    }

    /**
     * Escapes a value so that it can be placed between single quotes in a JavaScript string literal that is itself
     * rendered inline in an HTML script block.
     * <p>
     * Backslashes, both quote characters, line terminators (including U+2028 and U+2029, which end a line in
     * JavaScript source), other control characters and the angle brackets are escaped. Escaping {@code <} and
     * {@code >} keeps sequences such as {@code </script>} and {@code <!--} from being seen by the HTML parser.
     *
     * @param value the raw value, may be null
     * @return the escaped value, never null
     */
    public static String escapeJavaScriptString(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\' -> out.append("\\\\");
                case '\'' -> out.append("\\'");
                case '"' -> out.append("\\\"");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                case '<' -> out.append("\\u003C");
                case '>' -> out.append("\\u003E");
                case 0x2028 -> out.append("\\u2028");
                case 0x2029 -> out.append("\\u2029");
                default -> {
                    if (c < 0x20 || c == 0x7F) {
                        out.append(String.format("\\u%04X", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }

    /**
     * Returns the type for the toastr
     *
     * @return
     */
    public ToastrType getType() {
        if (type == null) {
            return ToastrType.Info;
        }
        return type;
    }

    /**
     * Sets the type for the toastr
     *
     * @param type
     */
    @SuppressWarnings("unchecked")
    public J setType(ToastrType type) {
        this.type = type;
        return (J) this;
    }

    /**
     * Returns the message of the toaster
     *
     * @return
     */
    public String getMessage() {
        if (message == null) {
            message = "";
        }
        return message;
    }

    /**
     * Returns the title of the toastr
     *
     * @return
     */
    public String getTitle() {
        return title;
    }

    /**
     * Sets the title of the toastr
     *
     * @param title
     */
    @SuppressWarnings("unchecked")
    public J setTitle(String title) {
        this.title = title;
        return (J) this;
    }

    /**
     * Sets the message of the toaster. The raw text is stored and escaped when the script is rendered.
     *
     * @param message
     */
    @SuppressWarnings("unchecked")
    public J setMessage(String message) {
        this.message = message;
        return (J) this;
    }
}
