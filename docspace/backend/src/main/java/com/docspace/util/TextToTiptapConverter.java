package com.docspace.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts an uploaded .txt or .md file into Tiptap JSON so that the editor
 * can open it with formatting (headings, lists, bold, italic, inline code).
 *
 * Supported markdown (kept small on purpose):
 *   # Heading 1 ... ###### Heading 6
 *   - item / * item / + item        -> bullet list
 *   1. item                         -> numbered list
 *   **bold**, __bold__, *italic*, _italic_, `code`
 */
public final class TextToTiptapConverter {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.*)$");
    private static final Pattern BULLET = Pattern.compile("^\\s*[-*+]\\s+(.*)$");
    private static final Pattern ORDERED = Pattern.compile("^\\s*\\d+[.)]\\s+(.*)$");
    private static final Pattern INLINE = Pattern.compile(
            "(\\*\\*(.+?)\\*\\*|__(.+?)__|\\*(.+?)\\*|(?<![A-Za-z0-9])_(.+?)_(?![A-Za-z0-9])|`(.+?)`)");

    private TextToTiptapConverter() {
    }

    /** Plain text: every non-empty line becomes a paragraph. */
    public static String fromPlainText(String text) {
        ArrayNode content = MAPPER.createArrayNode();
        for (String line : normalize(text).split("\n")) {
            if (!line.isBlank()) {
                content.add(paragraph(line.strip(), false));
            }
        }
        return wrap(content);
    }

    /** Markdown: headings, lists and basic inline formatting. */
    public static String fromMarkdown(String markdown) {
        ArrayNode content = MAPPER.createArrayNode();
        List<String> paragraphLines = new ArrayList<>();
        ArrayNode currentList = null;
        String currentListType = null;

        for (String line : normalize(markdown).split("\n")) {
            Matcher heading = HEADING.matcher(line.strip());
            Matcher bullet = BULLET.matcher(line);
            Matcher ordered = ORDERED.matcher(line);

            if (line.isBlank()) {
                flushParagraph(content, paragraphLines);
                currentList = null;
                currentListType = null;
            } else if (heading.matches()) {
                flushParagraph(content, paragraphLines);
                currentList = null;
                currentListType = null;
                ObjectNode h = MAPPER.createObjectNode().put("type", "heading");
                h.putObject("attrs").put("level", heading.group(1).length());
                h.set("content", inline(heading.group(2).strip()));
                content.add(h);
            } else if (bullet.matches() || ordered.matches()) {
                flushParagraph(content, paragraphLines);
                boolean isBullet = bullet.matches();
                String type = isBullet ? "bulletList" : "orderedList";
                if (currentList == null || !type.equals(currentListType)) {
                    ObjectNode list = MAPPER.createObjectNode().put("type", type);
                    currentList = list.putArray("content");
                    currentListType = type;
                    content.add(list);
                }
                String itemText = (isBullet ? bullet : ordered).group(1).strip();
                ObjectNode item = MAPPER.createObjectNode().put("type", "listItem");
                item.putArray("content").add(paragraph(itemText, true));
                currentList.add(item);
            } else {
                currentList = null;
                currentListType = null;
                paragraphLines.add(line.strip());
            }
        }
        flushParagraph(content, paragraphLines);
        return wrap(content);
    }

    // ---------------- helpers ----------------

    private static String normalize(String s) {
        return s == null ? "" : s.replace("\r\n", "\n").replace("\r", "\n");
    }

    private static void flushParagraph(ArrayNode content, List<String> lines) {
        if (!lines.isEmpty()) {
            content.add(paragraph(String.join(" ", lines), true));
            lines.clear();
        }
    }

    private static ObjectNode paragraph(String text, boolean parseInline) {
        ObjectNode p = MAPPER.createObjectNode().put("type", "paragraph");
        ArrayNode nodes = parseInline ? inline(text) : singleText(text);
        if (!nodes.isEmpty()) {
            p.set("content", nodes);
        }
        return p;
    }

    private static ArrayNode singleText(String text) {
        ArrayNode arr = MAPPER.createArrayNode();
        if (!text.isEmpty()) {
            arr.add(textNode(text, null));
        }
        return arr;
    }

    /** Splits a line into text nodes, adding bold / italic / code marks. */
    private static ArrayNode inline(String text) {
        ArrayNode nodes = MAPPER.createArrayNode();
        Matcher m = INLINE.matcher(text);
        int last = 0;
        while (m.find()) {
            if (m.start() > last) {
                nodes.add(textNode(text.substring(last, m.start()), null));
            }
            if (m.group(2) != null) {
                nodes.add(textNode(m.group(2), "bold"));
            } else if (m.group(3) != null) {
                nodes.add(textNode(m.group(3), "bold"));
            } else if (m.group(4) != null) {
                nodes.add(textNode(m.group(4), "italic"));
            } else if (m.group(5) != null) {
                nodes.add(textNode(m.group(5), "italic"));
            } else {
                nodes.add(textNode(m.group(6), "code"));
            }
            last = m.end();
        }
        if (last < text.length()) {
            nodes.add(textNode(text.substring(last), null));
        }
        return nodes;
    }

    private static ObjectNode textNode(String text, String mark) {
        ObjectNode n = MAPPER.createObjectNode().put("type", "text").put("text", text);
        if (mark != null) {
            n.putArray("marks").addObject().put("type", mark);
        }
        return n;
    }

    private static String wrap(ArrayNode content) {
        ObjectNode doc = MAPPER.createObjectNode().put("type", "doc");
        if (content.isEmpty()) {
            content.add(MAPPER.createObjectNode().put("type", "paragraph"));
        }
        doc.set("content", content);
        return doc.toString();
    }
}
