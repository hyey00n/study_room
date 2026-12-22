package com.syntaxerror.api.like;

import com.syntaxerror.api.post.PostNotFoundException;
import com.syntaxerror.api.post.PostRepository;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * 익명 하트 기능. 로그인 없이, 브라우저가 만든 임의의 번호(visitorId)로 사람을 구분한다.
 * 같은 사람이 같은 글에 여러 번 눌러도 하트는 하나만 저장된다.
 */
@Service
@Transactional
public class LikeService {

    // 36글자 UUID 모양만 허용 (예: 3f2b8c1e-....). 이상한 값이 DB에 들어오지 않게 막는다.
    private static final Pattern VISITOR_ID = Pattern.compile("[0-9a-fA-F-]{36}");

    private final PostLikeRepository likeRepository;
    private final PostRepository postRepository;

    public LikeService(PostLikeRepository likeRepository, PostRepository postRepository) {
        this.likeRepository = likeRepository;
        this.postRepository = postRepository;
    }

    @Transactional(readOnly = true)
    public LikeResponse status(Long postId, String visitorId) {
        checkVisitorId(visitorId);
        checkPostExists(postId);
        return currentStatus(postId, visitorId);
    }

    public LikeResponse like(Long postId, String visitorId) {
        checkVisitorId(visitorId);
        checkPostExists(postId);
        if (!likeRepository.existsByPostIdAndVisitorId(postId, visitorId)) {
            try {
                likeRepository.saveAndFlush(new PostLike(postId, visitorId));
            } catch (DataIntegrityViolationException e) {
                // 거의 동시에 두 번 눌렀을 때: 이미 저장된 것이므로 그냥 넘어간다.
            }
        }
        return currentStatus(postId, visitorId);
    }

    public LikeResponse unlike(Long postId, String visitorId) {
        checkVisitorId(visitorId);
        checkPostExists(postId);
        likeRepository.deleteByPostIdAndVisitorId(postId, visitorId);
        return currentStatus(postId, visitorId);
    }

    private LikeResponse currentStatus(Long postId, String visitorId) {
        return new LikeResponse(
                likeRepository.countByPostId(postId), likeRepository.existsByPostIdAndVisitorId(postId, visitorId));
    }

    private void checkPostExists(Long postId) {
        if (!postRepository.existsByIdAndPublishedTrue(postId)) { // 비공개 글에는 하트를 못 누른다
            throw new PostNotFoundException(postId);
        }
    }

    private static void checkVisitorId(String visitorId) {
        if (visitorId == null || !VISITOR_ID.matcher(visitorId).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "visitorId 형식이 올바르지 않아요.");
        }
    }
}
