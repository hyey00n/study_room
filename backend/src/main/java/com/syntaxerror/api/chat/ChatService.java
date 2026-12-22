package com.syntaxerror.api.chat;

import com.syntaxerror.api.post.CategoryRepository;
import com.syntaxerror.api.post.Post;
import com.syntaxerror.api.post.PostRepository;
import com.syntaxerror.api.post.Tag;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 규칙으로 답하는 "내 노트 도우미". AI 모델은 쓰지 않아요.
 *
 * 질문을 받으면 위에서부터 차례로 확인해요.
 *  1. 고맙다는 말   → 인사로 답해요
 *  2. 도움말 요청   → 어떤 주제의 노트가 있는지 알려줘요
 *  3. 인사          → 사용법을 알려줘요
 *  4. 그 밖의 말    → 핵심 단어를 뽑아 노트를 검색하고, 찾은 노트를 추천해요
 */
@Service
@Transactional(readOnly = true)
public class ChatService {

    private static final int MAX_RESULTS = 5;
    private static final int MAX_SHOWN_CATEGORIES = 8;

    private static final List<String> THANKS_WORDS = List.of("고마워", "고맙", "감사", "땡큐", "thanks");
    private static final List<String> HELP_WORDS =
            List.of("도움말", "사용법", "뭐 할 수", "무엇을 할 수", "뭘 할 수", "help", "카테고리", "주제", "목록");
    private static final List<String> GREETING_STARTS = List.of("안녕", "반가", "ㅎㅇ", "하이", "헬로");
    private static final Set<String> GREETING_WORDS = Set.of("hi", "hello", "hey");

    private final PostRepository postRepository;
    private final CategoryRepository categoryRepository;

    public ChatService(PostRepository postRepository, CategoryRepository categoryRepository) {
        this.postRepository = postRepository;
        this.categoryRepository = categoryRepository;
    }

    public ChatResponse reply(String message) {
        String text = message == null ? "" : message.trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty()) {
            return ChatResponse.textOnly("궁금한 내용을 입력해 주세요. 예: 해시가 뭐야?");
        }
        if (containsAny(text, THANKS_WORDS)) {
            return ChatResponse.textOnly("도움이 됐다니 다행이에요! 또 궁금한 게 있으면 물어보세요.");
        }
        if (containsAny(text, HELP_WORDS)) {
            return ChatResponse.textOnly(helpMessage());
        }
        if (isGreeting(text)) {
            return ChatResponse.textOnly("안녕하세요! 저는 이 블로그의 노트에서 답을 찾아주는 도우미예요. "
                    + "궁금한 개념을 입력해 보세요. 예: 해시가 뭐야? / JWT 알려줘");
        }
        return searchNotes(message.trim());
    }

    private ChatResponse searchNotes(String message) {
        List<String> keywords = KeywordExtractor.extract(message);
        if (keywords.isEmpty()) {
            return ChatResponse.textOnly("검색할 단어를 찾지 못했어요. 궁금한 개념을 단어로 적어 주세요. 예: 세션, 해시, 소켓");
        }

        List<NoteSearcher.Note> notes = postRepository.findAllWithCategoryAndTags().stream()
                .map(ChatService::toNote)
                .toList();
        List<NoteSearcher.Hit> hits = NoteSearcher.search(notes, keywords, MAX_RESULTS);

        String keywordText = String.join(", ", keywords);
        if (hits.isEmpty()) {
            return ChatResponse.textOnly("'" + keywordText + "' 와 관련된 노트를 찾지 못했어요.\n" + helpMessage());
        }
        List<ChatResult> results = hits.stream()
                .map(hit -> new ChatResult(
                        hit.note().id(), hit.note().title(), hit.note().category(), hit.snippet()))
                .toList();
        return new ChatResponse("'" + keywordText + "' 와 관련된 노트를 " + results.size() + "개 찾았어요. 관련 있는 순서예요.", results);
    }

    private String helpMessage() {
        List<String> names = categoryRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(category -> category.getName())
                .limit(MAX_SHOWN_CATEGORIES)
                .toList();
        if (names.isEmpty()) {
            return "아직 등록된 노트가 없어요.";
        }
        return "이런 주제의 노트가 있어요: " + String.join(", ", names) + "\n궁금한 단어를 입력하면 관련 노트를 찾아드려요.";
    }

    /** DB 에서 읽은 글(Post)을 검색용 단순 모양(Note)으로 바꾼다. */
    private static NoteSearcher.Note toNote(Post post) {
        List<String> tagNames = post.getTags().stream().map(Tag::getName).toList();
        return new NoteSearcher.Note(
                post.getId(),
                post.getTitle(),
                post.getCategory().getName(),
                tagNames,
                post.getContentMd(),
                post.getWrittenOn());
    }

    private static boolean containsAny(String text, List<String> words) {
        return words.stream().anyMatch(text::contains);
    }

    /** "안녕", "hi" 처럼 짧은 인사말만 인사로 본다. ("history" 같은 단어는 인사가 아니다) */
    private static boolean isGreeting(String text) {
        String onlyLetters = text.replaceAll("[^a-z0-9가-힣ㄱ-ㅎ]", "");
        if (GREETING_WORDS.contains(onlyLetters)) {
            return true;
        }
        return onlyLetters.length() <= 10 && GREETING_STARTS.stream().anyMatch(onlyLetters::startsWith);
    }
}
