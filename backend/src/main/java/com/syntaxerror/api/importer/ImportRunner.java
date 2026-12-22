package com.syntaxerror.api.importer;

import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 프로필이 import 일 때만 한 번 실행돼요. 평소 서버에서는 동작하지 않아요. */
@Component
@Profile("import")
public class ImportRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ImportRunner.class);

    private final BlogImportService importService;
    private final String importPath;
    private final boolean overwrite;

    public ImportRunner(
            BlogImportService importService,
            @Value("${import.path:}") String importPath,
            @Value("${import.overwrite:false}") boolean overwrite) {
        this.importService = importService;
        this.importPath = importPath;
        this.overwrite = overwrite;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (importPath.isBlank()) {
            throw new IllegalArgumentException("--import.path=study-room 폴더 경로 를 알려 주세요.");
        }
        BlogImportService.Result result = importService.importFrom(Path.of(importPath), overwrite);
        log.info("글 이전 완료: 새로 {}개, 덮어씀 {}개, 건너뜀 {}개", result.created(), result.updated(), result.skipped());
    }
}
