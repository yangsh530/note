CREATE TABLE IF NOT EXISTS category (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  parent_id BIGINT NULL COMMENT '上级分类ID，顶级分类为NULL',
  name VARCHAR(50) NOT NULL COMMENT '分类名称',
  color VARCHAR(20) NOT NULL DEFAULT '#6366f1' COMMENT '分类标识色，格式#RRGGBB',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '同级排序值，越小越靠前',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_category_name (name),
  KEY idx_category_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS note (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  category_id BIGINT NOT NULL COMMENT '所属分类ID',
  title VARCHAR(200) NOT NULL COMMENT '笔记标题',
  content MEDIUMTEXT NOT NULL COMMENT '笔记正文（Markdown）',
  deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否在回收站：0-正常，1-已删除',
  deleted_at DATETIME NULL COMMENT '移入回收站时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_note_category (category_id),
  KEY idx_note_updated (updated_at),
  KEY idx_note_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
