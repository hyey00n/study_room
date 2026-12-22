package com.syntaxerror.api.chat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 노트들에 점수를 매겨서 관련 있는 순서로 돌려줘요. (AI 없이 규칙만 써요)
 *
 * 점수 규칙 (검색 단어 하나마다)
 *  - 제목에 들어 있으면      +10
 *  - 태그에 들어 있으면      + 6
 *  - 카테고리에 들어 있으면  + 4
 *  - 본문에 나오면 나온 횟수만큼 +1 (최대 5)
 * 점수가 같으면 최근 글이 먼저예요.
 */
public final class NoteSearcher {

    static final int TITLE_SCORE = 10;
    static final int TAG_SCORE = 6;
    static final int CATEGORY_SCORE = 4;
    static final int CONTENT_MAX_SCORE = 5;

    private static final int SNIPPET_BEFORE = 30;
    private static final int SNIPPET_LENGTH = 100;

    /** 검색 대상 노트 하나. DB 엔티티 대신 이 단순한 모양으로 바꿔서 검색해요. */
    public record Note(
            Long id, String title, String category, List<String> tags, String content, LocalDate writtenOn) {
    }

    /** 검색 결과 하나: 노트 + 점수 + 본문 일부(미리보기). */
    public record Hit(Note note, int score, String snippet) {
    }

    private NoteSearcher() {
    }

    public static List<Hit> search(List<Note> notes, List<String> keywords, int limit) {
        List<Hit> hits = new ArrayList<>();
        for (Note note : notes) {
            int score = score(note, keywords);
            if (score > 0) {
                hits.add(new Hit(note, score, snippet(note, keywords)));
            }
        }
        hits.sort(Comparator.comparingInt(Hit::score)
                .reversed()
                .thenComparing(hit -> hit.note().writtenOn(), Comparator.reverseOrder()));
        return hits.size() > limit ? new ArrayList<>(hits.subList(0, limit)) : hits;
    }

    static int score(Note note, List<String> keywords) {
        String title = lower(note.title());
        String category = lower(note.category());
        String content = lower(note.content());

        int total = 0;
        for (String keyword : keywords) {
            if (title.contains(keyword)) {
                total += TITLE_SCORE;
            }
            if (note.tags().stream().anyMatch(tag -> lower(tag).contains(keyword))) {
                total += TAG_SCORE;
            }
            if (category.contains(keyword)) {
                total += CATEGORY_SCORE;
            }
            total += Math.min(count(content, keyword), CONTENT_MAX_SCORE);
        }
        return total;
    }

    /** 본문에서 검색 단어가 처음 나오는 곳 근처를 잘라서 보여준다. 본문에 없으면 글머리를 보여준다. */
    static String snippet(Note note, List<String> keywords) {
        String text = cleanMarkdown(note.content());
        String lowerText = text.toLowerCase(Locale.ROOT);

        int found = -1;
        for (String keyword : keywords) {
            int index = lowerText.indexOf(keyword);
            if (index >= 0 && (found < 0 || index < found)) {
                found = index;
            }
        }
        int start = found < 0 ? 0 : Math.max(0, found - SNIPPET_BEFORE);
        int end = Math.min(text.length(), start + SNIPPET_LENGTH);

        String piece = text.substring(start, end).trim();
        return (start > 0 ? "…" : "") + piece + (end < text.length() ? "…" : "");
    }

    /**
     * 미리보기에 쓰기 좋게 글을 깨끗하게 만든다.
     *  - {% raw %} 같은 블로그 전용 태그 삭제
     *  - [글자](주소) 링크는 글자만 남김
     *  - #, *, `, ---, | 같은 마크다운 기호 삭제, 줄바꿈과 연속 공백은 한 칸으로
     */
    static String cleanMarkdown(String markdown) {
        return markdown
                .replaceAll("\\{%.*?%\\}", " ")
                .replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)", "$1")
                .replaceAll("-{3,}", " ")
                .replaceAll("[`#*>|_]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static int count(String text, String keyword) {
        int count = 0;
        int from = 0;
        while (count < CONTENT_MAX_SCORE) {
            int index = text.indexOf(keyword, from);
            if (index < 0) {
                break;
            }
            count++;
            from = index + keyword.length();
        }
        return count;
    }

    private static String lower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }
}
