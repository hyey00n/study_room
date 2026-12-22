package com.syntaxerror.api.like;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 익명 하트 API. 로그인은 필요 없다.
 *   GET    /api/posts/{id}/likes?visitorId=...  하트 개수와 내가 눌렀는지
 *   PUT    /api/posts/{id}/like?visitorId=...   하트 누르기
 *   DELETE /api/posts/{id}/like?visitorId=...   하트 취소
 */
@RestController
@RequestMapping("/api/posts/{postId}")
public class LikeController {

    private final LikeService likeService;

    public LikeController(LikeService likeService) {
        this.likeService = likeService;
    }

    @GetMapping("/likes")
    public LikeResponse status(@PathVariable Long postId, @RequestParam String visitorId) {
        return likeService.status(postId, visitorId);
    }

    @PutMapping("/like")
    public LikeResponse like(@PathVariable Long postId, @RequestParam String visitorId) {
        return likeService.like(postId, visitorId);
    }

    @DeleteMapping("/like")
    public LikeResponse unlike(@PathVariable Long postId, @RequestParam String visitorId) {
        return likeService.unlike(postId, visitorId);
    }
}
