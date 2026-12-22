package com.syntaxerror.api.post;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PostService {

    private static final int MAX_PAGE_SIZE = 50;

    private final PostRepository postRepository;
    private final CategoryRepository categoryRepository;

    public PostService(PostRepository postRepository, CategoryRepository categoryRepository) {
        this.postRepository = postRepository;
        this.categoryRepository = categoryRepository;
    }

    public PageResponse<PostSummaryResponse> list(Long categoryId, int page, int size) {
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "writtenOn").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<Post> posts = categoryId == null
                ? postRepository.findAll(pageable)
                : postRepository.findByCategoryId(categoryId, pageable);
        return PageResponse.from(posts.map(PostSummaryResponse::from));
    }

    public PostDetailResponse get(Long id) {
        return postRepository
                .findDetailById(id)
                .map(PostDetailResponse::from)
                .orElseThrow(() -> new PostNotFoundException(id));
    }

    public List<CategoryResponse> categories() {
        return categoryRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(CategoryResponse::from)
                .toList();
    }
}
