package com.syntaxerror.api.admin;

import com.syntaxerror.api.post.CategoryRequest;
import com.syntaxerror.api.post.CategoryResponse;
import com.syntaxerror.api.post.PostDetailResponse;
import com.syntaxerror.api.post.PostRequest;
import com.syntaxerror.api.post.PostWriteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 로그인한 관리자만 호출할 수 있다. 검사는 AdminAuthInterceptor 가 한다. */
@RestController
@RequestMapping("/api/admin")
public class AdminPostController {

    private final PostWriteService writeService;

    public AdminPostController(PostWriteService writeService) {
        this.writeService = writeService;
    }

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
