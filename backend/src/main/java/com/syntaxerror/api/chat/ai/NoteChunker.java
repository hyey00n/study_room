package com.syntaxerror.api.chat.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 긴 노트를 작은 조각(청크)으로 나누고, 질문과 관련 있는 조각만 고른다.
 * 노트를 통째로 AI 에게 보내면 비싸고 답이 흐려져서, 필요한 부분만 보내려는 거예요.
 *
 * 규칙은 항상 같아요(무작위 없음). 같은 질문에는 같은 조각이 골라져요.
 */
final class NoteChunker {

    /** 조각 하나의 최대 글자 수 */
    static final int CHUNK_CHARS = 500;

    private NoteChunker() {
    }

    /** 빈 줄(문단) 기준으로 모아서 CHUNK_CHARS 이하 조각으로 나눈다. 너무 긴 문단은 글자 수대로 자른다. */
    static List<String> split(String content) {
        List<String> chunks = new ArrayList<>();
        if (content == null || content.isBlank()) {
            return chunks;
        }
        StringBuilder current = new StringBuilder();
        for (String paragraph : content.strip().split("\\n\\s*\\n")) {
            for (String piece : cutLong(paragraph.strip())) {
                // 지금 조각에 더 넣으면 넘칠 때만 새 조각을 시작한다.
                if (current.length() > 0 && current.length() + piece.length() + 2 > CHUNK_CHARS) {
                    chunks.add(current.toString());
                    current.setLength(0);
                }
                if (current.length() > 0) {
                    current.append("\n\n");
                }
                current.append(piece);
            }
        }
        if (current.length() > 0) {
            chunks.add(current.toString());
        }
        return chunks;
    }

    /**
     * 검색 단어가 많이 들어 있는 조각을 최대 maxChunks 개 고른다. (원래 노트의 순서대로 돌려준다)
     * 단어가 들어 있는 조각이 하나도 없으면(제목만 맞은 경우) 노트의 앞부분 조각을 돌려준다.
     */
    static List<String> pickRelevant(String content, List<String> keywords, int maxChunks) {
        List<String> chunks = split(content);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            if (score(chunks.get(i), keywords) > 0) {
                order.add(i);
            }
        }
        if (order.isEmpty()) {
            return chunks.subList(0, Math.min(maxChunks, chunks.size()));
        }
        // 점수가 높은 순(같으면 앞쪽 조각 먼저)으로 maxChunks 개를 뽑고, 다시 노트 순서로 정렬한다.
        order.sort(Comparator.comparingInt((Integer i) -> score(chunks.get(i), keywords))
                .reversed()
                .thenComparingInt(i -> i));
        List<Integer> picked = new ArrayList<>(order.subList(0, Math.min(maxChunks, order.size())));
        picked.sort(Comparator.naturalOrder());
        return picked.stream().map(chunks::get).toList();
    }

    private static List<String> cutLong(String paragraph) {
        List<String> pieces = new ArrayList<>();
        for (int start = 0; start < paragraph.length(); start += CHUNK_CHARS) {
            pieces.add(paragraph.substring(start, Math.min(start + CHUNK_CHARS, paragraph.length())));
        }
        return pieces;
    }

    /** 조각 안에 검색 단어가 나온 횟수의 합 */
    private static int score(String chunk, List<String> keywords) {
        String lower = chunk.toLowerCase(Locale.ROOT);
        int total = 0;
        for (String keyword : keywords) {
            int from = 0;
            while ((from = lower.indexOf(keyword, from)) >= 0) {
                total++;
                from += keyword.length();
            }
        }
        return total;
    }
}
