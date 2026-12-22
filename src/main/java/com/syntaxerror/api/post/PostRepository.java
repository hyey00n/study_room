package com.syntaxerror.api.post;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, Long> {

    @Override
    @EntityGraph(attributePaths = "category")
    Page<Post> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Post> findByCategoryId(Long categoryId, Pageable pageable);

    Optional<Post> findBySourcePath(String sourcePath);

    @Query("select p from Post p join fetch p.category left join fetch p.tags where p.id = :id")
    Optional<Post> findDetailById(@Param("id") Long id);
}
