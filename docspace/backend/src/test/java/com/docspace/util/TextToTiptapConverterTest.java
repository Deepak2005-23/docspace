package com.docspace.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TextToTiptapConverterTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void plainText_eachLineBecomesParagraph() throws Exception {
        JsonNode doc = mapper.readTree(TextToTiptapConverter.fromPlainText("Line one\n\nLine two\r\nLine three"));

        assertEquals("doc", doc.get("type").asText());
        assertEquals(3, doc.get("content").size());
        assertEquals("paragraph", doc.get("content").get(0).get("type").asText());
        assertEquals("Line two", doc.get("content").get(1).get("content").get(0).get("text").asText());
    }

    @Test
    void emptyFile_stillGivesValidDocumentWithOneParagraph() throws Exception {
        JsonNode doc = mapper.readTree(TextToTiptapConverter.fromPlainText(""));

        assertEquals(1, doc.get("content").size());
        assertEquals("paragraph", doc.get("content").get(0).get("type").asText());
    }

    @Test
    void markdown_headingsListsAndInlineMarks() throws Exception {
        String md = """
                # Title
                Some **bold** and *italic* text.

                - one
                - two

                1. first
                2. second
                """;
        JsonNode content = mapper.readTree(TextToTiptapConverter.fromMarkdown(md)).get("content");

        // 1) heading level 1
        assertEquals("heading", content.get(0).get("type").asText());
        assertEquals(1, content.get(0).get("attrs").get("level").asInt());

        // 2) paragraph with bold + italic marks
        JsonNode para = content.get(1);
        assertEquals("paragraph", para.get("type").asText());
        assertEquals("bold", para.get("content").get(1).get("marks").get(0).get("type").asText());
        assertEquals("bold", para.get("content").get(1).get("text").asText());
        assertEquals("italic", para.get("content").get(3).get("marks").get(0).get("type").asText());

        // 3) bullet list with 2 items
        assertEquals("bulletList", content.get(2).get("type").asText());
        assertEquals(2, content.get(2).get("content").size());

        // 4) ordered list with 2 items
        assertEquals("orderedList", content.get(3).get("type").asText());
        assertEquals(2, content.get(3).get("content").size());
    }

    @Test
    void markdown_headingLevelsAreRespected() throws Exception {
        JsonNode content = mapper.readTree(TextToTiptapConverter.fromMarkdown("### Third level")).get("content");

        assertEquals(3, content.get(0).get("attrs").get("level").asInt());
        assertEquals("Third level", content.get(0).get("content").get(0).get("text").asText());
    }
}
