package gtnhqol.dashboard.infotext;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.helpers.DefaultHandler;

/** An InGame Info XML file, read into its areas, lines and values. */
public final class IgiFile {

    private static final Set<String> TEXT_TYPES = new HashSet<>(Arrays.asList("str", "num", "var"));
    private static final Map<String, String> TYPE_ALIASES = new HashMap<>();

    static {
        alias("str", "string");
        alias("num", "number", "int", "integer", "float", "double");
        alias("var", "variable");
        alias("op", "operation");
        alias("max", "maximum");
        alias("min", "minimum");
        alias("trans", "translate");
        alias("formattedtime", "rltimef");
        alias("icon", "img", "image");
        alias("greater", "more");
        alias("less", "lesser");
        alias("equal", "equals");
        alias("contains", "in");
        alias("mod", "modulo");
        alias("modi", "modint", "moduloi", "moduloint");
        alias("pct", "percent", "percentage");
    }
    private static final Pattern CONFIG_ENTRY = Pattern.compile("[A-Z]:(?:\"([^\"]*)\"|([^=<]*))=(.*)");

    final Map<Area, List<List<Value>>> areas;

    /** Each area's lines, each a list of values. */
    public Map<Area, List<List<Value>>> areas() {
        return areas;
    }

    private IgiFile(Map<Area, List<List<Value>>> areas) {
        this.areas = areas;
    }

    private static void alias(String type, String... aliases) {
        for (String alias : aliases) {
            TYPE_ALIASES.put(alias, type);
        }
    }

    public static IgiFile read(File file) throws IOException {
        try (InputStream input = Files.newInputStream(file.toPath())) {
            return read(input);
        }
    }

    /** Throws an exception with the line of the mistake when the file is not readable XML. */
    static IgiFile read(InputStream input) throws IOException {
        Element root;
        try {
            root = createReader().parse(input)
                .getDocumentElement();
        } catch (SAXParseException e) {
            throw new IOException("Line " + e.getLineNumber() + ": " + e.getMessage(), e);
        } catch (SAXException | ParserConfigurationException e) {
            throw new IOException(e.getMessage(), e);
        }
        Map<Area, List<List<Value>>> areas = new EnumMap<>(Area.class);
        for (Element lines : getChildren(root)) {
            Area area = lines.getNodeName()
                .equalsIgnoreCase("lines") ? Area.read(lines.getAttribute("at")) : null;
            if (area == null) {
                continue;
            }
            List<List<Value>> read = new ArrayList<>();
            for (Element line : getChildren(lines)) {
                if (line.getNodeName()
                    .equalsIgnoreCase("line")) {
                    read.add(readValues(line));
                }
            }
            // Like InGame Info XML, a second list for the same area replaces the first
            areas.put(area, read);
        }
        return new IgiFile(areas);
    }

    /** So a file can not make the game open other files or websites. */
    private static DocumentBuilder createReader() throws ParserConfigurationException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        DocumentBuilder reader = factory.newDocumentBuilder();
        reader.setErrorHandler(new DefaultHandler());
        return reader;
    }

    private static List<Value> readValues(Element parent) {
        List<Value> values = new ArrayList<>();
        for (Element element : getChildren(parent)) {
            String type = element.getNodeName()
                .equalsIgnoreCase("value") ? element.getAttribute("type") : element.getNodeName();
            type = type.toLowerCase(Locale.ROOT);
            type = TYPE_ALIASES.getOrDefault(type, type);
            values.add(
                TEXT_TYPES.contains(type) ? new Value(type, element.getTextContent(), Collections.emptyList())
                    : new Value(type, null, readValues(element)));
        }
        return values;
    }

    /** Only the elements, without the text and comments between them. */
    private static List<Element> getChildren(Element parent) {
        List<Element> children = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i)
                .getNodeType() == Node.ELEMENT_NODE) {
                children.add((Element) nodes.item(i));
            }
        }
        return children;
    }

    /**
     * One value of a line: text for str, num and var, otherwise the values inside it. Types the import does not know
     * are kept, so they can be shown as mistakes instead of going missing.
     */
    public static final class Value {

        final String type;
        final String text;
        final List<Value> values;

        private Value(String type, String text, List<Value> values) {
            this.type = type;
            this.text = text;
            this.values = values;
        }
    }

    /** The nine spots of the screen InGame Info XML can draw at. */
    public enum Area {

        TOP_LEFT(InfoTextBlock.Alignment.LEFT, "2 2"),
        TOP_CENTER(InfoTextBlock.Alignment.CENTER, "0 2"),
        TOP_RIGHT(InfoTextBlock.Alignment.RIGHT, "-2 2"),
        MIDDLE_LEFT(InfoTextBlock.Alignment.LEFT, "2 0"),
        MIDDLE_CENTER(InfoTextBlock.Alignment.CENTER, "0 0"),
        MIDDLE_RIGHT(InfoTextBlock.Alignment.RIGHT, "-2 0"),
        BOTTOM_LEFT(InfoTextBlock.Alignment.LEFT, "2 -2"),
        BOTTOM_CENTER(InfoTextBlock.Alignment.CENTER, "0 -45"),
        BOTTOM_RIGHT(InfoTextBlock.Alignment.RIGHT, "-2 -2");

        public final InfoTextBlock.Alignment alignment;
        public final String defaultOffset;

        Area(InfoTextBlock.Alignment alignment, String defaultOffset) {
            this.alignment = alignment;
            this.defaultOffset = defaultOffset;
        }

        /** Its key in the config, like topleft. */
        public String getConfigName() {
            return name().replace("_", "")
                .toLowerCase(Locale.ROOT);
        }

        public float getAnchorX() {
            return ordinal() % 3 / 2F;
        }

        public float getAnchorY() {
            return ordinal() / 3 / 2F;
        }

        /** Like InGame Info XML: starts with top, mid or bot, ends with left, center or right. Null otherwise. */
        static Area read(String name) {
            String lower = name.toLowerCase(Locale.ROOT);
            String row = lower.startsWith("top") ? "TOP"
                : lower.startsWith("mid") ? "MIDDLE" : lower.startsWith("bot") ? "BOTTOM" : null;
            String column = lower.endsWith("left") ? "LEFT"
                : lower.endsWith("center") ? "CENTER" : lower.endsWith("right") ? "RIGHT" : null;
            return row != null && column != null ? valueOf(row + "_" + column) : null;
        }
    }

    /**
     * InGame Info XML's config, as "category.key" to value. Forge 1.7.10 wrote it as categories in braces holding lines
     * like S:filename=InGameInfo.xml, with a key in quotes when it has a character like a bracket.
     */
    public static Map<String, String> readConfig(List<String> lines) {
        Map<String, String> values = new HashMap<>();
        Deque<String> categories = new ArrayDeque<>();
        boolean inList = false;
        for (String raw : lines) {
            String line = raw.trim();
            // A list's values are on lines of their own until the closing >
            if (inList) {
                inList = !line.equals(">");
                continue;
            }
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("~")) {
                continue;
            }
            Matcher entry = CONFIG_ENTRY.matcher(line);
            if (entry.matches()) {
                String key = entry.group(1) != null ? entry.group(1) : entry.group(2);
                values.put((categories.isEmpty() ? "" : categories.peekLast() + ".") + key, entry.group(3));
            } else if (line.endsWith("<")) {
                inList = true;
            } else if (line.endsWith("{")) {
                categories.addLast(line.substring(0, line.length() - 1).trim().replace("\"", ""));
            } else if (line.equals("}")) {
                categories.pollLast();
            }
        }
        return values;
    }
}
