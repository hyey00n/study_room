package com.syntaxerror.api.chat.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class NoteChunkerTest {

    /** 글자 수가 n 인 문단을 만든다. */
    private static String paragraph(String word, int length) {
        return (word + " ").repeat(length / (word.length() + 1) + 1).substring(0, length);
    }

    @Test
    void 짧은_글은_조각_하나다() {
        List<String> chunks = NoteChunker.split("첫 문단\n\n둘째 문단");

        assertEquals(1, chunks.size());
        assertEquals("첫 문단\n\n둘째 문단", chunks.get(0));
    }

    @Test
    void 긴_글은_조각_크기_이하로_나눈다() {
        String content = paragraph("가나다", 400) + "\n\n" + paragraph("라마바", 400) + "\n\n" + paragraph("사아자", 1200);

        List<String> chunks = NoteChunker.split(content);

        assertTrue(chunks.size() >= 3);
        assertTrue(chunks.stream().allMatch(chunk -> chunk.length() <= NoteChunker.CHUNK_CHARS));
    }

    @Test
    void 빈_글은_조각이_없다() {
        assertTrue(NoteChunker.split(null).isEmpty());
        assertTrue(NoteChunker.split("  ").isEmpty());
    }

    @Test
    void 검색_단어가_있는_조각만_노트_순서대로_고른다() {
        // 490자 문단은 옆 문단과 합치면 500자를 넘으니 각각 따로 조각이 된다. (조각 4개)
        String content = paragraph("해시", 490) + "\n\n" + "JWT는 토큰이에요. jwt jwt" + "\n\n"
                + paragraph("세션", 490) + "\n\n" + "마지막 jwt 이야기";

        List<String> picked = NoteChunker.pickRelevant(content, List.of("jwt"), 3);

        assertEquals(2, picked.size());
        assertTrue(picked.get(0).contains("JWT는 토큰이에요."));
        assertTrue(picked.get(1).contains("마지막 jwt 이야기"));
    }

    @Test
    void 짧은_문단은_앞_조각에_합쳐진다() {
        String content = paragraph("해시", 450) + "\n\n" + "짧은 문단";

        assertEquals(1, NoteChunker.split(content).size());
    }

    @Test
    void 조각이_많으면_점수_높은_조각을_고르고_원래_순서로_돌려준다() {
        String content = "jwt 한 번" + "\n\n" + paragraph("가", 480) + "\n\n" + "jwt jwt jwt 세 번" + "\n\n"
                + paragraph("나", 480) + "\n\n" + "jwt jwt 두 번";

        List<String> picked = NoteChunker.pickRelevant(content, List.of("jwt"), 2);

        assertEquals(2, picked.size());
        assertTrue(picked.get(0).contains("세 번"));
        assertTrue(picked.get(1).contains("두 번"));
    }

    @Test
    void 검색_단어가_본문에_없으면_앞부분_조각을_돌려준다() {
        String content = paragraph("가", 480) + "\n\n" + paragraph("나", 480) + "\n\n" + paragraph("다", 480);

        List<String> picked = NoteChunker.pickRelevant(content, List.of("jwt"), 2);

        assertEquals(2, picked.size());
        assertTrue(picked.get(0).startsWith("가"));
    }
}
