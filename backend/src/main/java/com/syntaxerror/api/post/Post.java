package com.syntaxerror.api.post;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/** 글 하나. DB 의 posts 표 한 줄과 1:1 로 대응한다. */
@Entity
@Table(name = "posts")
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false)
    private String title;

    @Column(name = "source_path")
    private String sourcePath;

    @Column(name = "content_md", nullable = false, columnDefinition = "MEDIUMTEXT")
    private String contentMd;

    @Column(name = "written_on", nullable = false)
    private LocalDate writtenOn;

    // true 면 누구나 볼 수 있고, false 면 관리자만 볼 수 있다.
    @Column(name = "is_public", nullable = false)
    private boolean published = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "post_tags",
            joinColumns = @JoinColumn(name = "post_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<Tag> tags = new LinkedHashSet<>();

    protected Post() {
    }

    public Post(Category category, String title, String sourcePath, String contentMd, LocalDate writtenOn) {
        this.category = category;
        this.title = title;
        this.sourcePath = sourcePath;
        this.contentMd = contentMd;
        this.writtenOn = writtenOn;
    }

    public void update(Category category, String title, String contentMd, LocalDate writtenOn) {
        this.category = category;
        this.title = title;
        this.contentMd = contentMd;
        this.writtenOn = writtenOn;
    }

    public void changeVisibility(boolean published) {
        this.published = published;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Category getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public String getSourcePath() {
        return sourcePath;
    }

    public String getContentMd() {
        return contentMd;
    }

    public LocalDate getWrittenOn() {
        return writtenOn;
    }

    public boolean isPublished() {
        return published;
    }

    public Set<Tag> getTags() {
        return tags;
    }
}
