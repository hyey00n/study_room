package com.syntaxerror.api.chat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 질문 문장에서 "검색할 핵심 단어"만 뽑아요.
 *
 * 예) "JWT랑 세션 차이가 뭐야?"  →  [jwt, 세션]
 *
 * 하는 일
 *  1. 한글 덩어리와 영어·숫자 덩어리로 잘라요.      (jwt랑 → jwt / 랑)
 *  2. "토큰이", "해시는" 같은 조사를 떼어내요.        (토큰이 → 토큰)
 *  3. "뭐야", "알려줘" 같은 질문용 말은 버려요.
 */
public final class KeywordExtractor {

    // 한글만 이어진 덩어리, 또는 영어·숫자·+#. 이 이어진 덩어리
    private static final Pattern TOKEN = Pattern.compile("[가-힣]+|[a-z0-9+#.]+");

    private static final int MIN_LENGTH = 2;

    // 조사·어미. 긴 것부터 확인해야 "이랑"이 "랑"보다 먼저 떼어져요.
    private static final List<String> PARTICLES = List.of(
                    "이에요", "에서는", "이라는", "이라고", "인가요", "에서", "으로", "한테", "까지", "부터", "이란", "이랑",
                    "이야", "이고", "이며", "에는", "에요", "예요", "라는", "인가", "란", "랑", "과", "와", "은", "는", "이",
                    "가", "을", "를", "의", "도", "만", "에", "로", "야", "요")
            .stream()
            .sorted(Comparator.comparingInt(String::length).reversed())
            .toList();

    // 검색 단어로 쓰지 않을 말 (질문 표현)
    private static final Set<String> STOP_WORDS = new HashSet<>(List.of(
            "뭐", "뭐야", "뭐지", "뭐예요", "뭐에요", "뭔가요", "뭐가", "무엇", "무엇인가요", "무슨", "어떤", "어떻게", "왜",
            "알려줘", "알려줘요", "알려주세요", "알려", "설명", "설명해", "설명해줘", "설명해주세요", "보여줘", "보여주세요",
            "찾아줘", "찾아주세요", "정리", "정리해줘", "노트", "글", "관련", "대해", "대해서", "대한", "좀", "해줘",
            "해주세요", "있어", "있나요", "있어요", "차이", "차이점", "그리고", "그럼", "혹시", "궁금해", "궁금해요",
            "질문", "내용", "what", "is", "are", "the", "how", "to", "explain", "about", "tell", "me", "show", "and",
            "of", "in", "a", "an"));

    private KeywordExtractor() {
    }

    /** 중복 없이, 말한 순서대로 돌려준다. 쓸 만한 단어가 없으면 빈 목록. */
    public static List<String> extract(String message) {
        Set<String> keywords = new LinkedHashSet<>();
        if (message == null) {
            return new ArrayList<>(keywords);
        }
        Matcher matcher = TOKEN.matcher(message.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            String word = trimDots(matcher.group());
            if (isKorean(word)) {
                word = stripParticle(word);
            }
            if (word.length() >= MIN_LENGTH && !STOP_WORDS.contains(word)) {
                keywords.add(word);
            }
        }
        return new ArrayList<>(keywords);
    }

    /** 이미 질문용 말(뭐야 등)이면 그대로 두고, 아니면 끝의 조사를 한 번 떼어낸다. */
    private static String stripParticle(String word) {
        if (STOP_WORDS.contains(word)) {
            return word;
        }
        for (String particle : PARTICLES) {
            // 떼고 나서도 2글자 이상 남을 때만 떼요. ("가수"의 "수" 같은 사고 방지)
            if (word.endsWith(particle) && word.length() - particle.length() >= MIN_LENGTH) {
                return word.substring(0, word.length() - particle.length());
            }
        }
        return word;
    }

    private static boolean isKorean(String word) {
        return !word.isEmpty() && word.charAt(0) >= '가' && word.charAt(0) <= '힣';
    }

    /** "jwt." 처럼 문장 끝 마침표가 붙은 경우 정리. (c++, c# 은 그대로 둔다) */
    private static String trimDots(String word) {
        int start = 0;
        int end = word.length();
        while (start < end && word.charAt(start) == '.') {
            start++;
        }
        while (end > start && word.charAt(end - 1) == '.') {
            end--;
        }
        return word.substring(start, end);
    }
}
