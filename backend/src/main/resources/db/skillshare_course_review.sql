-- 课程评价/打分（评价闭环）
-- 执行方式：在已初始化 skillshare 库的基础上执行本脚本

DROP TABLE IF EXISTS `tb_course_review`;
CREATE TABLE `tb_course_review` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint(20) UNSIGNED NOT NULL COMMENT '关联订单id',
  `user_id` bigint(20) UNSIGNED NOT NULL COMMENT '评价用户id',
  `talent_id` bigint(20) UNSIGNED NOT NULL COMMENT '导师id',
  `course_id` bigint(20) UNSIGNED NOT NULL COMMENT '课程id',
  `rating` tinyint(1) UNSIGNED NOT NULL COMMENT '评分 1~5',
  `content` varchar(1024) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '评价内容',
  `is_anonymous` tinyint(1) UNSIGNED DEFAULT '0' COMMENT '是否匿名 0-否 1-是',
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_order_id` (`order_id`) USING BTREE,
  KEY `idx_course_id` (`course_id`) USING BTREE,
  KEY `idx_talent_id` (`talent_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=Compact;

