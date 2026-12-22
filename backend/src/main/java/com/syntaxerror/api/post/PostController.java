package com.syntaxerror.api.post;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @GetMapping("/posts")
    public PageResponse<PostSummaryResponse> list(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return postService.list(categoryId, page, size);
    }

    @GetMapping("/posts/{id}")
    public PostDetailResponse get(@PathVariable Long id) {
        return postService.get(id);
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return postService.categories();
    }
}
