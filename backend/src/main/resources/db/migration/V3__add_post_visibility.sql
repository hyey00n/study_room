-- 글마다 공개/비공개를 정한다. 기존 글은 모두 공개(TRUE)로 시작한다.
ALTER TABLE posts ADD COLUMN is_public BOOLEAN NOT NULL DEFAULT TRUE;
