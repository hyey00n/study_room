package com.syntaxerror.api.admin;

import com.syntaxerror.api.post.CategoryRequest;
import com.syntaxerror.api.post.CategoryResponse;
import com.syntaxerror.api.post.PostDetailResponse;
import com.syntaxerror.api.post.PageResponse;
import com.syntaxerror.api.post.PostRequest;
import com.syntaxerror.api.post.PostService;
import com.syntaxerror.api.post.PostSummaryResponse;
import com.syntaxerror.api.post.PostWriteService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 로그인한 관리자만 호출할 수 있다. 검사는 AdminAuthInterceptor 가 한다. */
@RestController
@RequestMapping("/api/admin")
public class AdminPostController {

    private final PostWriteService writeService;
    private final PostService postService;

    public AdminPostController(PostWriteService writeService, PostService postService) {
        this.writeService = writeService;
        this.postService = postService;
    }

    // ── 조회: 비공개 글도 포함해서 보여준다 ──

    @GetMapping("/posts")
    public PageResponse<PostSummaryResponse> list(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "30") int size) {
        return postService.adminList(page, size);
    }

    @GetMapping("/posts/{id}")
    public PostDetailResponse get(@PathVariable Long id) {
        return postService.adminGet(id);
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return postService.adminCategories();
    }

    // ── 쓰기 ──

    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public PostDetailResponse create(@Valid @RequestBody PostRequest request) {
        return writeService.create(request);
    }

    @PutMapping("/posts/{id}")
    public PostDetailResponse update(@PathVariable Long id, @Valid @RequestBody PostRequest request) {
        return writeService.update(id, request);
    }

    @DeleteMapping("/posts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        writeService.delete(id);
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest request) {
        return writeService.createCategory(request);
    }
}
