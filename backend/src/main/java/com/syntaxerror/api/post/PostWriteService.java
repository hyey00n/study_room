package com.syntaxerror.api.post;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** 글과 카테고리를 "쓰는" 기능 모음 (만들기, 고치기, 지우기). 관리자 API 가 사용한다. */
@Service
@Transactional
public class PostWriteService {

    private static final int DEFAULT_SORT_ORDER = 999;

    private final PostRepository postRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;

    public PostWriteService(
            PostRepository postRepository, CategoryRepository categoryRepository, TagRepository tagRepository) {
        this.postRepository = postRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
    }

    public PostDetailResponse create(PostRequest request) {
        Post post = new Post(
                findCategory(request.categoryId()), request.title().trim(), null, request.content(), request.writtenOn());
        post.getTags().addAll(resolveTags(request.tags()));
        post.changeVisibility(request.published() == null || request.published()); // 비어 있으면 공개
        postRepository.save(post);
        return PostDetailResponse.from(post);
    }

    public PostDetailResponse update(Long id, PostRequest request) {
        Post post = postRepository.findDetailById(id).orElseThrow(() -> new PostNotFoundException(id));
        post.update(findCategory(request.categoryId()), request.title().trim(), request.content(), request.writtenOn());
        post.getTags().clear();
        post.getTags().addAll(resolveTags(request.tags()));
        if (request.published() != null) { // 비어 있으면 지금 상태를 그대로 둔다
            post.changeVisibility(request.published());
        }
        return PostDetailResponse.from(post);
    }

    public void delete(Long id) {
        if (!postRepository.existsById(id)) {
            throw new PostNotFoundException(id);
        }
        postRepository.deleteById(id);
    }

    public CategoryResponse createCategory(CategoryRequest request) {
        String name = request.name().trim();
        Category category = categoryRepository
                .findByName(name)
                .orElseGet(() -> categoryRepository.save(new Category(name, DEFAULT_SORT_ORDER)));
        return CategoryResponse.from(category);
    }

    private Category findCategory(Long categoryId) {
        return categoryRepository
                .findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "카테고리를 찾을 수 없어요."));
    }

    private Set<Tag> resolveTags(List<String> names) {
        Set<Tag> tags = new LinkedHashSet<>();
        if (names == null) {
            return tags;
        }
        for (String raw : names) {
            String name = raw.trim();
            if (!name.isEmpty()) {
                tags.add(tagRepository.findByName(name).orElseGet(() -> tagRepository.save(new Tag(name))));
            }
        }
        return tags;
    }
}
