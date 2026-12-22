package com.syntaxerror.api.post;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderBySortOrderAscNameAsc();

    Optional<Category> findByName(String name);

    /** 공개 글이 하나라도 있는 카테고리만. (비공개 글만 있는 카테고리 이름이 밖으로 새지 않게) */
    @Query("select c from Category c where exists (select 1 from Post p where p.category = c and p.published = true)"
            + " order by c.sortOrder asc, c.name asc")
    List<Category> findPublicCategories();
}
