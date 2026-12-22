package com.syntaxerror.api.like;

import com.syntaxerror.api.common.AttemptCounter;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 익명 하트 API. 로그인은 필요 없다.
 *   GET    /api/posts/{id}/likes?visitorId=...  하트 개수와 내가 눌렀는지
 *   PUT    /api/posts/{id}/like?visitorId=...   하트 누르기
 *   DELETE /api/posts/{id}/like?visitorId=...   하트 취소
 *
 * 방문자 번호(visitorId)는 누구나 바꿀 수 있어서, 숫자를 부풀리는 도배를 막으려고
 * 한 IP 에서 하트 누르기/취소를 1분에 30번까지만 받는다. (429)
 */
@RestController
@RequestMapping("/api/posts/{postId}")
public class LikeController {

    private static final int MAX_CHANGES = 30;
    private static final Duration CHANGE_WINDOW = Duration.ofMinutes(1);

    private final LikeService likeService;
    private final AttemptCounter changes = new AttemptCounter(MAX_CHANGES, CHANGE_WINDOW);

    public LikeController(LikeService likeService) {
        this.likeService = likeService;
    }

    @GetMapping("/likes")
    public LikeResponse status(@PathVariable Long postId, @RequestParam String visitorId) {
        return likeService.status(postId, visitorId);
    }

    @PutMapping("/like")
    public LikeResponse like(@PathVariable Long postId, @RequestParam String visitorId, HttpServletRequest http) {
        checkNotTooFast(http);
        return likeService.like(postId, visitorId);
    }

    @DeleteMapping("/like")
    public LikeResponse unlike(@PathVariable Long postId, @RequestParam String visitorId, HttpServletRequest http) {
        checkNotTooFast(http);
        return likeService.unlike(postId, visitorId);
    }

    /** 너무 자주 누르면 거절하고, 아니면 한 번 센다. */
    private void checkNotTooFast(HttpServletRequest http) {
        String ip = http.getRemoteAddr();
        if (changes.isLimited(ip)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "잠시 후에 다시 눌러 주세요.");
        }
        changes.add(ip);
    }
}
