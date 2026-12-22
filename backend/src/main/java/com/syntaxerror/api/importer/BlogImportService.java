package com.syntaxerror.api.importer;

import com.syntaxerror.api.post.Category;
import com.syntaxerror.api.post.CategoryRepository;
import com.syntaxerror.api.post.Post;
import com.syntaxerror.api.post.PostRepository;
import com.syntaxerror.api.post.Tag;
import com.syntaxerror.api.post.TagRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * study-room 저장소의 notes/**.md 를 DB로 옮겨요. 이미 DB에 있는 글은 기본으로 건드리지 않아요(관리자 화면에서 고친 내용 보호).
 * overwrite 를 켜면 .md 내용으로 덮어써요.
 */
@Service
public class BlogImportService {

    static final String NO_TAG = "기타";
    private static final int DEFAULT_SORT_ORDER = 999;

    private final PostRepository postRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;

    public BlogImportService(
            PostRepository postRepository, CategoryRepository categoryRepository, TagRepository tagRepository) {
        this.postRepository = postRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
    }

    public record Result(int created, int updated, int skipped) {
    }

    @Transactional
    public Result importFrom(Path root, boolean overwrite) {
        Path notesDir = root.resolve("notes");
        if (!Files.isDirectory(notesDir)) {
            throw new IllegalArgumentException("notes 폴더를 찾을 수 없어요: " + notesDir);
        }
        Map<String, Integer> menuOrder = readMenuOrder(root.resolve("menus"));

        int created = 0;
        int updated = 0;
        int skipped = 0;
        // 글 파일을 하나씩 읽어서 DB 에 넣는다
        for (Path file : markdownFiles(notesDir)) {
            String sourcePath = root.relativize(file).toString().replace('\\', '/');
            FrontMatter fm = parse(file, sourcePath);

            String title = require(fm, "title", sourcePath);
            String parent = require(fm, "parent", sourcePath);
            LocalDate writtenOn = parseDate(require(fm, "date", sourcePath), sourcePath);

            Category category = findOrCreateCategory(parent, menuOrder);
            Set<Tag> tags = findOrCreateTags(fm.values().get("category"));

            // 이미 DB 에 있는 글인지 확인: 있고 덮어쓰기가 꺼져 있으면 건너뛴다
            Post post = postRepository.findBySourcePath(sourcePath).orElse(null);
            if (post != null && !overwrite) {
                skipped++;
                continue;
            }
            if (post == null) {
                post = new Post(category, title, sourcePath, fm.body(), writtenOn);
                created++;
            } else {
                post.update(category, title, fm.body(), writtenOn);
                post.getTags().clear();
                updated++;
            }
            post.getTags().addAll(tags);
            postRepository.save(post);
        }
        return new Result(created, updated, skipped);
    }

    /** 같은 이름의 카테고리가 있으면 그걸 쓰고, 없으면 메뉴 순서(nav_order)를 붙여 새로 만든다. */
    private Category findOrCreateCategory(String name, Map<String, Integer> menuOrder) {
        return categoryRepository
                .findByName(name)
                .orElseGet(() -> categoryRepository.save(
                        new Category(name, menuOrder.getOrDefault(name, DEFAULT_SORT_ORDER))));
    }

    /** 태그 이름으로 태그를 찾고, 없으면 만든다. 비어 있거나 "기타" 면 태그를 달지 않는다. */
    private Set<Tag> findOrCreateTags(String tagName) {
        Set<Tag> tags = new LinkedHashSet<>();
        if (tagName != null && !tagName.isBlank() && !NO_TAG.equals(tagName)) {
            tags.add(tagRepository.findByName(tagName).orElseGet(() -> tagRepository.save(new Tag(tagName))));
        }
        return tags;
    }

    private Map<String, Integer> readMenuOrder(Path menusDir) {
        Map<String, Integer> order = new HashMap<>();
        if (!Files.isDirectory(menusDir)) {
            return order;
        }
        for (Path file : markdownFiles(menusDir)) {
            try {
                FrontMatter fm = FrontMatter.parse(read(file));
                String title = fm.values().get("title");
                String navOrder = fm.values().get("nav_order");
                if (title != null && navOrder != null) {
                    order.put(title, Integer.parseInt(navOrder));
                }
            } catch (IllegalArgumentException ignored) {
                // 메뉴 순서를 못 읽어도 글 이전은 계속해요.
            }
        }
        return order;
    }

    private static FrontMatter parse(Path file, String sourcePath) {
        try {
            return FrontMatter.parse(read(file));
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(sourcePath + ": " + e.getMessage(), e);
        }
    }

    private static String require(FrontMatter fm, String key, String sourcePath) {
        String value = fm.values().get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(sourcePath + ": 머리말에 '" + key + "' 가 없어요.");
        }
        return value;
    }

    private static LocalDate parseDate(String value, String sourcePath) {
        try {
            return LocalDate.parse(value.length() > 10 ? value.substring(0, 10) : value);
        } catch (RuntimeException e) {
            throw new IllegalStateException(sourcePath + ": 날짜 형식이 올바르지 않아요 (" + value + ")", e);
        }
    }

    private static List<Path> markdownFiles(Path dir) {
        try (Stream<Path> stream = Files.walk(dir)) {
            return stream.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".md"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
