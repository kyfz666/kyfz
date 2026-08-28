package com.example.aiproject.workflow;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StructuredOutputParserTest {

    private final StructuredOutputParser parser = new StructuredOutputParser();

    @Test
    void parsesPlainAndFencedJson() {
        assertThat(parser.parse("{\"pages\":[\"home\"]}").get("pages").get(0).asText())
                .isEqualTo("home");
        assertThat(parser.parse("```json\n{\"count\":2}\n```").get("count").asInt())
                .isEqualTo(2);
    }

    @Test
    void rejectsMalformedJson() {
        assertThatThrownBy(() -> parser.parse("not json"))
                .isInstanceOf(StructuredOutputException.class);
    }
}
