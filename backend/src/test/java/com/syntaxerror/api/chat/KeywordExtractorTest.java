package com.syntaxerror.api.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class KeywordExtractorTest {

    @Test
    void 조사와_질문_표현을_빼고_핵심_단어만_남긴다() {
        assertEquals(List.of("jwt", "세션"), KeywordExtractor.extract("JWT랑 세션 차이가 뭐야?"));
    }

    @Test
    void 영어는_소문자로_바꾸고_뒤의_조사는_떼어낸다() {
        assertEquals(List.of("bcrypt"), KeywordExtractor.extract("Bcrypt란?"));
    }

    @Test
    void 조사를_떼면_한_글자만_남는_말은_그대로_둔다() {
        assertEquals(List.of("지도"), KeywordExtractor.extract("지도"));
    }

    @Test
    void 쓸_만한_단어가_없으면_빈_목록을_돌려준다() {
        assertTrue(KeywordExtractor.extract("뭐야?").isEmpty());
        assertTrue(KeywordExtractor.extract("").isEmpty());
        assertTrue(KeywordExtractor.extract(null).isEmpty());
    }

    @Test
    void 같은_단어는_한_번만_담는다() {
        assertEquals(List.of("세션"), KeywordExtractor.extract("세션 세션이"));
    }

    @Test
    void 기호가_붙은_이름도_그대로_뽑는다() {
        assertEquals(List.of("c++"), KeywordExtractor.extract("C++ 알려줘"));
    }
}
