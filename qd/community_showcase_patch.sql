SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 用户头像改成本地可访问路径
UPDATE `tb_user` SET `icon` = '/images/default-avatar.png' WHERE `id` = 1;
UPDATE `tb_user` SET `icon` = '/images/talent-zhangsan.png' WHERE `id` = 2;
UPDATE `tb_user` SET `icon` = '/images/talent-lisi.png' WHERE `id` = 3;
UPDATE `tb_user` SET `icon` = '/images/talent-wangwu.png' WHERE `id` = 4;
UPDATE `tb_user` SET `icon` = '/images/talent-zhaoliu.png' WHERE `id` = 5;

-- 心得封面图改成本地路径，并同步评论数量
UPDATE `tb_showcase`
SET
  `user_id` = 5,
  `images` = '/images/talent-zhangsan.png,/images/talent-lisi.png',
  `comments` = 3
WHERE `id` = 1;

UPDATE `tb_showcase`
SET
  `user_id` = 2,
  `images` = '/images/talent-lisi.png,/images/talent-zhangsan.png',
  `comments` = 2
WHERE `id` = 2;

UPDATE `tb_showcase`
SET
  `user_id` = 3,
  `images` = '/images/talent-zhaoliu.png,/images/default-showcase.png',
  `comments` = 4
WHERE `id` = 3;

-- 重建示例评论数据，保证前端详情页总数与列表一致
DELETE FROM `tb_showcase_comments` WHERE `showcase_id` IN (1, 2, 3);

INSERT INTO `tb_showcase_comments`
(`id`, `user_id`, `showcase_id`, `parent_id`, `answer_id`, `content`, `liked`, `status`, `create_time`, `update_time`)
VALUES
(1001, 2, 1, 0, 0, '我也上过这门课，JVM 和并发那部分确实讲得特别清楚。', 6, 0, NOW(), NOW()),
(1002, 3, 1, 0, 0, '张三老师的简历修改建议也很有帮助，面试方向一下就明确了。', 4, 0, NOW(), NOW()),
(1003, 5, 1, 0, 0, '看完你的心得我也准备去报名这门课了。', 2, 0, NOW(), NOW()),
(1004, 2, 2, 0, 0, '李四老师的项目实战部分很强，适合想做作品集的人。', 5, 0, NOW(), NOW()),
(1005, 4, 2, 0, 0, '这门课的前后端联调讲得很细，跟着做下来收获很大。', 3, 0, NOW(), NOW()),
(1006, 3, 3, 0, 0, '赵六老师纠音真的很细，我的流利度也提升了不少。', 8, 0, NOW(), NOW()),
(1007, 2, 3, 0, 0, '7.5 分真的厉害，想知道你主要练了多久？', 2, 0, NOW(), NOW()),
(1008, 4, 3, 0, 0, '口语陪练最怕模板化，这位老师的反馈很有针对性。', 3, 0, NOW(), NOW()),
(1009, 5, 3, 0, 0, '我试听过一节，发音和逻辑框架都会一起帮你调整。', 1, 0, NOW(), NOW());

SET FOREIGN_KEY_CHECKS = 1;
