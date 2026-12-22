package com.syntaxerror.api.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class FrontMatterTest {

    @Test
    void 머리말과_본문을_나눈다() {
        FrontMatter fm = FrontMatter.parse("---\ntitle: \"자연어 처리(NLP)\"\nparent: AI · RAG\ndate: 2026-09-11\ncategory: 기타\n---\n\n- 첫 줄\n");

        assertEquals("자연어 처리(NLP)", fm.values().get("title"));
        assertEquals("AI · RAG", fm.values().get("parent"));
        assertEquals("2026-09-11", fm.values().get("date"));
        assertEquals("- 첫 줄\n", fm.body());
    }

    @Test
    void 윈도우_줄바꿈도_읽는다() {
        FrontMatter fm = FrontMatter.parse("---\r\ntitle: 제목\r\n---\r\n본문\r\n");

        assertEquals("제목", fm.values().get("title"));
        assertEquals("본문\n", fm.body());
    }

    @Test
    void 제목에_콜론이_있어도_첫_콜론만_나눈다() {
        FrontMatter fm = FrontMatter.parse("---\ntitle: 1강: 구조\n---\n본문");

        assertEquals("1강: 구조", fm.values().get("title"));
    }

    @Test
    void 머리말이_없으면_예외를_던진다() {
        assertThrows(IllegalArgumentException.class, () -> FrontMatter.parse("# 제목만 있는 글"));
    }
}
