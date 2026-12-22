package com.syntaxerror.api.post;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 이름에 Public / PublishedTrue 가 들어간 것은 "공개 글만" 읽는다. (사용자 화면, 검색, 챗봇, 하트용)
 * 그렇지 않은 것(findAll, findDetailById)은 비공개 글도 포함한다. (관리자 전용)
 */
public interface PostRepository extends JpaRepository<Post, Long> {

    // ── 관리자용: 비공개 글도 포함 ──
    @Override
    @EntityGraph(attributePaths = "category")
    Page<Post> findAll(Pageable pageable);

    @Query("select p from Post p join fetch p.category left join fetch p.tags where p.id = :id")
    Optional<Post> findDetailById(@Param("id") Long id);

    Optional<Post> findBySourcePath(String sourcePath);

    // ── 공개 글만 ──
    @EntityGraph(attributePaths = "category")
    Page<Post> findByPublishedTrue(Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Post> findByCategoryIdAndPublishedTrue(Long categoryId, Pageable pageable);

    @Query("select p from Post p join fetch p.category left join fetch p.tags where p.id = :id and p.published = true")
    Optional<Post> findPublicDetailById(@Param("id") Long id);

    boolean existsByIdAndPublishedTrue(Long id);

    /** 챗봇 검색용: 모든 공개 글을 카테고리·태그와 함께 한 번에 읽어온다. (글이 수천 개로 늘면 검색 방식을 바꿔야 해요) */
    @Query("select distinct p from Post p join fetch p.category left join fetch p.tags where p.published = true")
    List<Post> findAllPublicWithCategoryAndTags();
}
