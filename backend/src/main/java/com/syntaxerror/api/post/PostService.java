package com.syntaxerror.api.post;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 글을 "읽는" 기능 모음. (쓰기는 PostWriteService)
 * 사용자 화면용 메서드는 공개 글만, admin 으로 시작하는 메서드는 비공개 글까지 보여준다.
 */
@Service
@Transactional(readOnly = true)
public class PostService {

    private static final int MAX_PAGE_SIZE = 50;
    // 최신 글이 위로: 글 날짜 내림차순, 같은 날이면 나중에 만든 글이 먼저
    private static final Sort NEWEST_FIRST =
            Sort.by(Sort.Direction.DESC, "writtenOn").and(Sort.by(Sort.Direction.DESC, "id"));

    private final PostRepository postRepository;
    private final CategoryRepository categoryRepository;

    public PostService(PostRepository postRepository, CategoryRepository categoryRepository) {
        this.postRepository = postRepository;
        this.categoryRepository = categoryRepository;
    }

    // ── 사용자 화면용 (공개 글만) ──

    /** 글 목록. categoryId 가 없으면 전체, 있으면 그 카테고리만 보여준다. */
    public PageResponse<PostSummaryResponse> list(Long categoryId, int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<Post> posts = categoryId == null
                ? postRepository.findByPublishedTrue(pageable)
                : postRepository.findByCategoryIdAndPublishedTrue(categoryId, pageable);
        return PageResponse.from(posts.map(PostSummaryResponse::from));
    }

    public PostDetailResponse get(Long id) {
        return postRepository
                .findPublicDetailById(id)
                .map(PostDetailResponse::from)
                .orElseThrow(() -> new PostNotFoundException(id));
    }

    public List<CategoryResponse> categories() {
        return categoryRepository.findPublicCategories().stream()
                .map(CategoryResponse::from)
                .toList();
    }

    // ── 관리자용 (비공개 글 포함) ──

    public PageResponse<PostSummaryResponse> adminList(int page, int size) {
        return PageResponse.from(postRepository.findAll(pageable(page, size)).map(PostSummaryResponse::from));
    }

    public PostDetailResponse adminGet(Long id) {
        return postRepository
                .findDetailById(id)
                .map(PostDetailResponse::from)
                .orElseThrow(() -> new PostNotFoundException(id));
    }

    public List<CategoryResponse> adminCategories() {
        return categoryRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(CategoryResponse::from)
                .toList();
    }

    private static Pageable pageable(int page, int size) {
        int safePage = Math.max(page, 0); // 음수 페이지 방지
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE); // 1 ~ 50개로 제한
        return PageRequest.of(safePage, safeSize, NEWEST_FIRST);
    }
}
