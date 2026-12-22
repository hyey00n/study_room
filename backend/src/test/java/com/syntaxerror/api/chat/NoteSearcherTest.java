package com.syntaxerror.api.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class NoteSearcherTest {

    private static NoteSearcher.Note note(String title, List<String> tags, String content, LocalDate date) {
        return new NoteSearcher.Note(1L, title, "인증", tags, content, date);
    }

    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    @Test
    void 제목에_있는_글이_본문에만_있는_글보다_먼저_나온다() {
        var onlyContent = note("다른 글", List.of(), "jwt jwt jwt", DAY);
        var inTitle = note("JWT 구조", List.of(), "내용", DAY);

        var hits = NoteSearcher.search(List.of(onlyContent, inTitle), List.of("jwt"), 5);

        assertEquals("JWT 구조", hits.get(0).note().title());
        assertEquals("다른 글", hits.get(1).note().title());
    }

    @Test
    void 태그가_일치하면_점수를_더_받는다() {
        var withTag = note("글 하나", List.of("jwt"), "내용", DAY);
        var noTag = note("글 둘", List.of(), "내용", DAY);

        assertTrue(NoteSearcher.score(withTag, List.of("jwt")) > NoteSearcher.score(noTag, List.of("jwt")));
    }

    @Test
    void 점수가_같으면_최근_글이_먼저_나온다() {
        var older = note("해시 정리", List.of(), "내용", LocalDate.of(2026, 1, 1));
        var newer = note("해시 개념", List.of(), "내용", LocalDate.of(2026, 12, 1));

        var hits = NoteSearcher.search(List.of(older, newer), List.of("해시"), 5);

        assertEquals("해시 개념", hits.get(0).note().title());
    }

    @Test
    void 일치하는_글이_없으면_빈_목록을_돌려준다() {
        var hits = NoteSearcher.search(List.of(note("세션", List.of(), "쿠키", DAY)), List.of("소켓"), 5);

        assertTrue(hits.isEmpty());
    }

    @Test
    void 결과는_limit_개수까지만_돌려준다() {
        var notes = List.of(
                note("해시 1", List.of(), "a", DAY), note("해시 2", List.of(), "b", DAY), note("해시 3", List.of(), "c", DAY));

        assertEquals(2, NoteSearcher.search(notes, List.of("해시"), 2).size());
    }

    @Test
    void 미리보기는_검색_단어_근처를_보여준다() {
        var n = note("제목", List.of(), "앞부분 설명입니다. 해시는 되돌릴 수 없는 값이에요.", DAY);

        assertTrue(NoteSearcher.snippet(n, List.of("해시")).contains("해시는 되돌릴 수 없는"));
    }

    @Test
    void 미리보기에서_블로그_태그와_링크_문법을_걷어낸다() {
        assertEquals(
                "개념은 JWT 구조에 있어요",
                NoteSearcher.cleanMarkdown("{% raw %}개념은 [JWT 구조](03.html)에 있어요"));
    }
}
