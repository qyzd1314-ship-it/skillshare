/*
 Navicat Premium Data Transfer

 SkillShare 鎶€鑳藉叡浜钩鍙版暟鎹簱锛堝惈鍒濆鏁版嵁锛?
 Date: 2026-04-14
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for tb_skill_category
-- ----------------------------
DROP TABLE IF EXISTS `tb_skill_category`;
CREATE TABLE `tb_skill_category` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '涓婚敭',
  `name` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鍒嗙被鍚嶇О',
  `icon` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鍥炬爣',
  `sort` int(3) UNSIGNED DEFAULT NULL COMMENT '椤哄簭',
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 11 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Compact;

-- ----------------------------
-- Records of tb_skill_category
-- ----------------------------
INSERT INTO `tb_skill_category` VALUES (1, '缂栫▼寮€鍙?, '/types/code.png', 1, '2021-12-22 20:17:47', '2021-12-23 11:24:31');
INSERT INTO `tb_skill_category` VALUES (2, '鑱屼笟鎶€鑳?, '/types/career.png', 2, '2021-12-22 20:18:27', '2021-12-23 11:24:31');
INSERT INTO `tb_skill_category` VALUES (3, '璇█瀛︿範', '/types/language.png', 3, '2021-12-22 20:18:48', '2021-12-23 11:24:31');
INSERT INTO `tb_skill_category` VALUES (4, '璁捐鍒涙剰', '/types/design.png', 4, '2021-12-22 20:19:04', '2021-12-23 11:24:31');
INSERT INTO `tb_skill_category` VALUES (5, '闊充箰鑹烘湳', '/types/art.png', 5, '2021-12-22 20:19:27', '2021-12-23 11:24:31');
INSERT INTO `tb_skill_category` VALUES (6, '杩愬姩鍋ヨ韩', '/types/sport.png', 6, '2021-12-22 20:19:27', '2021-12-23 11:24:31');
INSERT INTO `tb_skill_category` VALUES (7, '鐢熸椿鍏磋叮', '/types/life.png', 7, '2021-12-22 20:19:27', '2021-12-23 11:24:31');
INSERT INTO `tb_skill_category` VALUES (8, '鑰冭瘯璁よ瘉', '/types/exam.png', 8, '2021-12-22 20:19:27', '2021-12-23 11:24:31');
INSERT INTO `tb_skill_category` VALUES (9, '鐞嗚储鎶曡祫', '/types/finance.png', 9, '2021-12-22 20:19:27', '2021-12-23 11:24:31');
INSERT INTO `tb_skill_category` VALUES (10, '蹇冪悊鍜ㄨ', '/types/psychology.png', 10, '2021-12-22 20:19:27', '2021-12-23 11:24:31');

-- ----------------------------
-- Table structure for tb_user
-- ----------------------------
DROP TABLE IF EXISTS `tb_user`;
CREATE TABLE `tb_user` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '涓婚敭',
  `phone` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '鎵嬫満鍙风爜',
  `password` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '瀵嗙爜锛屽姞瀵嗗瓨鍌?,
  `nick_name` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鏄电О',
  `icon` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鐢ㄦ埛澶村儚',
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_phone` (`phone`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1010 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Compact;

-- ----------------------------
-- Records of tb_user
-- ----------------------------
INSERT INTO `tb_user` (`id`, `phone`, `password`, `nick_name`, `icon`, `create_time`, `update_time`) VALUES
(1, '13800138000', '', '灏忔槑鍚屽', '/images/default-avatar.png', NOW(), NOW()),
(2, '13800138001', '', '鎶€鑳借揪浜哄紶涓?, '/images/talent-zhangsan.png', NOW(), NOW()),
(3, '13800138002', '', '缂栫▼瀵煎笀鏉庡洓', '/images/talent-lisi.png', NOW(), NOW()),
(4, '13800138003', '', '璁捐甯堢帇浜?, '/images/talent-wangwu.png', NOW(), NOW()),
(5, '13800138004', '', '鑻辫鏁欏笀璧靛叚', '/images/talent-zhaoliu.png', NOW(), NOW());

-- ----------------------------
-- Table structure for tb_talent
-- ----------------------------
DROP TABLE IF EXISTS `tb_talent`;
CREATE TABLE `tb_talent` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '涓婚敭',
  `user_id` bigint(20) UNSIGNED NOT NULL COMMENT '鍏宠仈鐢ㄦ埛id',
  `name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '瀵煎笀鏄电О/灞曠ず鍚嶇О',
  `real_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鐪熷疄濮撳悕',
  `type_id` bigint(20) UNSIGNED NOT NULL COMMENT '鎶€鑳藉垎绫籭d',
  `images` varchar(1024) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '瀵煎笀澶村儚/鐓х墖锛屽涓互","闅斿紑',
  `area` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鎵€鍦ㄥ煄甯傚尯鍩?,
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '璇︾粏鍦板潃锛堢嚎涓嬫巿璇惧湴鐐癸級',
  `x` double UNSIGNED NOT NULL COMMENT '缁忓害',
  `y` double UNSIGNED NOT NULL COMMENT '绾害',
  `hourly_rate` bigint(10) UNSIGNED DEFAULT NULL COMMENT '鏃惰柂锛堝厓/灏忔椂锛?,
  `total_lessons` int(10) UNSIGNED ZEROFILL NOT NULL DEFAULT '0000000000' COMMENT '绱鎺堣娆℃暟',
  `comments` int(10) UNSIGNED ZEROFILL NOT NULL DEFAULT '0000000000' COMMENT '绱瀛﹀憳璇勪环鏁?,
  `score` int(2) UNSIGNED ZEROFILL NOT NULL DEFAULT '00' COMMENT '璇勫垎锛?~5鍒嗭紝涔?0淇濆瓨锛岄伩鍏嶅皬鏁?,
  `intro` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '涓汉绠€浠?,
  `skills` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鎶€鑳芥爣绛撅紝JSON鏍煎紡',
  `verify_status` tinyint(1) UNSIGNED DEFAULT '0' COMMENT '璁よ瘉鐘舵€?0-鏈璇?1-瀹℃牳涓?2-宸茶璇?,
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_type_id` (`type_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 15 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Compact;

-- ----------------------------
-- Records of tb_talent
-- ----------------------------
INSERT INTO `tb_talent` (`id`, `user_id`, `name`, `real_name`, `type_id`, `images`, `area`, `address`, `x`, `y`, `hourly_rate`, `total_lessons`, `comments`, `score`, `intro`, `skills`, `verify_status`, `create_time`, `update_time`) VALUES
(1, 2, '鎶€鑳借揪浜哄紶涓?, '寮犱笁', 1, '/images/talent-zhangsan.png', '鍖椾含甯傛捣娣€鍖?, '涓叧鏉戝ぇ琛?鍙?, 116.397428, 39.90923, 200, 100, 50, 45, '5骞碕ava寮€鍙戠粡楠岋紝鏇惧氨鑱屼簬闃块噷宸村反锛屾搮闀縎pring Boot銆佸井鏈嶅姟鏋舵瀯銆侀珮骞跺彂绯荤粺璁捐', '["Java", "Spring Boot", "寰湇鍔?, "闈㈣瘯杈呭"]', 2, NOW(), NOW()),
(2, 3, '缂栫▼瀵煎笀鏉庡洓', '鏉庡洓', 1, '/images/talent-lisi.png', '鍖椾含甯傛湞闃冲尯', '鏈涗含SOHO', 116.480881, 39.996506, 300, 200, 120, 48, '10骞村叏鏍堝紑鍙戠粡楠岋紝鍓嶈吘璁珮绾у伐绋嬪笀锛岀簿閫氬墠鍚庣鎶€鏈爤', '["JavaScript", "Vue", "React", "Node.js", "Python"]', 2, NOW(), NOW()),
(3, 4, '璁捐甯堢帇浜?, '鐜嬩簲', 4, '/images/talent-wangwu.png', '涓婃捣甯傛郸涓滄柊鍖?, '闄嗗鍢撮噾铻嶄腑蹇?, 121.473701, 31.230416, 250, 80, 40, 46, '璧勬繁UI/UX璁捐甯堬紝鏇炬湇鍔″瀹?00寮轰紒涓氾紝鎿呴暱鍝佺墝璁捐鍜岀敤鎴蜂綋楠?, '["UI璁捐", "UX璁捐", "Figma", "Sketch", "鍝佺墝璁捐"]', 2, NOW(), NOW()),
(4, 5, '鑻辫鏁欏笀璧靛叚', '璧靛叚', 3, '/images/talent-zhaoliu.png', '骞垮窞甯傚ぉ娌冲尯', '鐝犳睙鏂板煄', 113.264434, 23.129162, 150, 300, 200, 49, '闆呮€?.5鍒嗭紝鎵樼118鍒嗭紝8骞磋嫳璇暀瀛︾粡楠岋紝甯姪500+瀛︾敓鎴愬姛鐣欏', '["闆呮€?, "鎵樼", "鍟嗗姟鑻辫", "鍙ｈ璁粌", "鐣欏鐢宠"]', 2, NOW(), NOW());

-- ----------------------------
-- Table structure for tb_follow
-- ----------------------------
DROP TABLE IF EXISTS `tb_follow`;
CREATE TABLE `tb_follow` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '涓婚敭',
  `user_id` bigint(20) UNSIGNED NOT NULL COMMENT '鐢ㄦ埛id',
  `follow_user_id` bigint(20) UNSIGNED NOT NULL COMMENT '鍏虫敞鐨勭敤鎴穒d',
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_follow` (`user_id`, `follow_user_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Compact;

-- ----------------------------
-- Records of tb_follow
-- ----------------------------
INSERT INTO `tb_follow` (`id`, `user_id`, `follow_user_id`, `create_time`) VALUES
(1, 1, 2, NOW()),
(2, 1, 3, NOW()),
(3, 1, 4, NOW());

-- ----------------------------
-- Table structure for tb_course
-- ----------------------------
DROP TABLE IF EXISTS `tb_course`;
CREATE TABLE `tb_course` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '涓婚敭',
  `talent_id` bigint(20) UNSIGNED NOT NULL COMMENT '瀵煎笀id',
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '璇剧▼鏍囬',
  `sub_title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '鍓爣棰?,
  `course_type` tinyint(1) UNSIGNED NOT NULL DEFAULT '1' COMMENT '璇剧▼绫诲瀷 1-绾夸笂瑙嗛 2-绾夸笅绾﹁',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '璇剧▼澶х翰/鍐呭鎻忚堪',
  `duration` int(4) UNSIGNED DEFAULT '60' COMMENT '璇剧▼鏃堕暱锛堝垎閽燂級',
  `price` bigint(10) UNSIGNED NOT NULL COMMENT '璇剧▼浠锋牸锛堝垎锛?,
  `original_price` bigint(10) UNSIGNED DEFAULT NULL COMMENT '鍘熶环锛堝垎锛?,
  `status` tinyint(1) UNSIGNED DEFAULT '1' COMMENT '璇剧▼鐘舵€?0-涓嬫灦 1-涓婃灦',
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_talent_id` (`talent_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Compact;

-- ----------------------------
-- Records of tb_course
-- ----------------------------
INSERT INTO `tb_course` (`id`, `talent_id`, `title`, `sub_title`, `course_type`, `content`, `duration`, `price`, `original_price`, `status`, `create_time`, `update_time`) VALUES
(1, 1, 'Java闈㈣瘯绐佸嚮鐝?, '澶у巶闈㈣瘯鎶€宸т笌鐪熼瑙ｆ瀽', 1, '1. 鏈绋嬪寘鍚?0鑺傜洿鎾\n2. 鎻愪緵闈㈣瘯璧勬枡鍖匼n3. 涓€瀵逛竴绠€鍘嗘寚瀵?, 120, 5000, 8000, 1, NOW(), NOW()),
(2, 1, 'Spring Boot瀹炴垬', '浠?鍒?鏋勫缓浼佷笟绾у簲鐢?, 1, '1. 椤圭洰瀹炴垬椹卞姩\n2. 婧愮爜绾ц瑙n3. 绛旂枒鏈嶅姟', 180, 8000, 12000, 1, NOW(), NOW()),
(3, 2, '鍓嶇鍏ㄦ爤寮€鍙?, 'Vue3 + Node.js鍏ㄦ爤寮€鍙?, 1, '1. 鍓嶅悗绔垎绂诲疄鎴榎n2. 閮ㄧ讲涓婄嚎鎸囧\n3. 婧愮爜鍒嗕韩', 240, 6000, 10000, 1, NOW(), NOW()),
(4, 3, 'UI璁捐鍏ラ棬鍒扮簿閫?, '闆跺熀纭€瀛﹁璁?, 1, '1. 璁捐杞欢鏁欏\n2. 浣滃搧闆嗘寚瀵糪n3. 灏变笟鎺ㄨ崘', 150, 4000, 6000, 1, NOW(), NOW()),
(5, 4, '闆呮€濆彛璇壒璁?, '1瀵?鍙ｈ闄粌', 2, '1. 妯℃嫙鐪熷疄鑰冭瘯\n2. 鍙戦煶绾犳\n3. 绛旈鎶€宸?, 60, 3000, 5000, 1, NOW(), NOW());

-- ----------------------------
-- Table structure for tb_flash_course
-- ----------------------------
DROP TABLE IF EXISTS `tb_flash_course`;
CREATE TABLE `tb_flash_course` (
  `course_id` bigint(20) UNSIGNED NOT NULL COMMENT '鍏宠仈鐨勮绋媔d',
  `stock` int(8) NOT NULL COMMENT '搴撳瓨',
  `limit_per_user` int(4) UNSIGNED DEFAULT '1' COMMENT '姣忎汉闄愯喘鏁伴噺',
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `begin_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鐢熸晥鏃堕棿',
  `end_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '澶辨晥鏃堕棿',
  `update_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`course_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '闄愭椂鐗规儬璇剧▼琛紝涓庤绋嬫槸涓€瀵逛竴鍏崇郴' ROW_FORMAT = Compact;

-- ----------------------------
-- Records of tb_flash_course
-- ----------------------------
INSERT INTO `tb_flash_course` (`course_id`, `stock`, `limit_per_user`, `create_time`, `begin_time`, `end_time`, `update_time`) VALUES
(1, 100, 1, NOW(), DATE_ADD(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 3 DAY), NOW()),
(3, 50, 1, NOW(), DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 4 DAY), NOW());

-- ----------------------------
-- Table structure for tb_time_slot
-- ----------------------------
DROP TABLE IF EXISTS `tb_time_slot`;
CREATE TABLE `tb_time_slot` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '涓婚敭',
  `talent_id` bigint(20) UNSIGNED NOT NULL COMMENT '瀵煎笀id',
  `slot_date` date NOT NULL COMMENT '鏃舵鏃ユ湡',
  `start_time` time NOT NULL COMMENT '寮€濮嬫椂闂?,
  `end_time` time NOT NULL COMMENT '缁撴潫鏃堕棿',
  `slot_type` tinyint(1) UNSIGNED NOT NULL DEFAULT '1' COMMENT '鏃舵绫诲瀷 1-绾夸笂 2-绾夸笅',
  `capacity` int(4) UNSIGNED NOT NULL DEFAULT '1' COMMENT '鍙绾﹀閲?,
  `booked` int(4) UNSIGNED NOT NULL DEFAULT '0' COMMENT '宸查绾︽暟閲?,
  `status` tinyint(1) UNSIGNED DEFAULT '1' COMMENT '鏃舵鐘舵€?0-鍏抽棴 1-寮€鏀?,
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_talent_id` (`talent_id`) USING BTREE,
  KEY `idx_slot_date` (`slot_date`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 8 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Compact;

-- ----------------------------
-- Records of tb_time_slot
-- ----------------------------
INSERT INTO `tb_time_slot` (`id`, `talent_id`, `slot_date`, `start_time`, `end_time`, `slot_type`, `capacity`, `booked`, `status`, `create_time`, `update_time`) VALUES
(1, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '09:00:00', '11:00:00', 1, 5, 0, 1, NOW(), NOW()),
(2, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '14:00:00', '16:00:00', 1, 5, 0, 1, NOW(), NOW()),
(3, 1, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '09:00:00', '11:00:00', 1, 5, 0, 1, NOW(), NOW()),
(4, 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '10:00:00', '12:00:00', 1, 3, 0, 1, NOW(), NOW()),
(5, 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '15:00:00', '17:00:00', 1, 3, 0, 1, NOW(), NOW()),
(6, 3, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '14:00:00', '16:00:00', 2, 4, 0, 1, NOW(), NOW()),
(7, 4, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '19:00:00', '21:00:00', 1, 2, 0, 1, NOW(), NOW());

-- ----------------------------
-- Table structure for tb_course_order
-- ----------------------------
DROP TABLE IF EXISTS `tb_course_order`;
CREATE TABLE `tb_course_order` (
  `id` bigint(20) UNSIGNED NOT NULL COMMENT '涓婚敭',
  `user_id` bigint(20) UNSIGNED NOT NULL COMMENT '涓嬪崟鐨勭敤鎴穒d',
  `course_id` bigint(20) UNSIGNED NOT NULL COMMENT '璐拱鐨勮绋媔d',
  `slot_id` bigint(20) UNSIGNED DEFAULT NULL COMMENT '棰勭害鏃舵id',
  `order_type` tinyint(1) UNSIGNED DEFAULT '1' COMMENT '璁㈠崟绫诲瀷 1-姝ｄ环璐拱 2-闄愭椂鐗规儬',
  `pay_type` tinyint(1) UNSIGNED DEFAULT NULL COMMENT '鏀粯鏂瑰紡 1锛氫綑棰濇敮浠橈紱2锛氭敮浠樺疂锛?锛氬井淇?,
  `status` tinyint(1) UNSIGNED DEFAULT '1' COMMENT '璁㈠崟鐘舵€侊紝1锛氭湭鏀粯锛?锛氬凡鏀粯锛?锛氬凡棰勭害锛?锛氭巿璇句腑锛?锛氬凡瀹屾垚锛?锛氬凡鍙栨秷锛?锛氶€€娆句腑锛?锛氬凡閫€娆?,
  `pay_amount` bigint(10) UNSIGNED DEFAULT NULL COMMENT '瀹炰粯閲戦锛堝垎锛?,
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '涓嬪崟鏃堕棿',
  `pay_time` timestamp NULL DEFAULT NULL COMMENT '鏀粯鏃堕棿',
  `lesson_time` timestamp NULL DEFAULT NULL COMMENT '涓婅鏃堕棿',
  `complete_time` timestamp NULL DEFAULT NULL COMMENT '瀹屾垚鏃堕棿',
  `refund_time` timestamp NULL DEFAULT NULL COMMENT '閫€娆炬椂闂?,
  `update_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_course_id` (`course_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Compact;

-- ----------------------------
-- Table structure for tb_lesson_booking
-- ----------------------------
DROP TABLE IF EXISTS `tb_lesson_booking`;
CREATE TABLE `tb_lesson_booking` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '涓婚敭',
  `user_id` bigint(20) UNSIGNED NOT NULL COMMENT '瀛﹀憳鐢ㄦ埛id',
  `talent_id` bigint(20) UNSIGNED NOT NULL COMMENT '瀵煎笀id',
  `slot_id` bigint(20) UNSIGNED NOT NULL COMMENT '棰勭害鏃舵id',
  `course_order_id` bigint(20) UNSIGNED DEFAULT NULL COMMENT '鍏宠仈璇剧▼璁㈠崟id',
  `status` tinyint(1) UNSIGNED DEFAULT '0' COMMENT '棰勭害鐘舵€?0-寰呬笂璇?1-鎺堣涓?2-宸插畬鎴?3-宸插彇娑?,
  `redeem_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鏍搁攢鐮?,
  `room_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '绾夸笂璇剧▼鎴块棿鍙凤紙绾夸笂璇句娇鐢級',
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `lesson_time` timestamp NULL DEFAULT NULL COMMENT '瀹為檯涓婅鏃堕棿',
  `complete_time` timestamp NULL DEFAULT NULL COMMENT '瀹屾垚/鏍搁攢鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_talent_id` (`talent_id`) USING BTREE,
  KEY `idx_slot_id` (`slot_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Compact;

-- ----------------------------
-- Table structure for tb_showcase
-- ----------------------------
DROP TABLE IF EXISTS `tb_showcase`;
CREATE TABLE `tb_showcase` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '涓婚敭',
  `talent_id` bigint(20) UNSIGNED DEFAULT NULL COMMENT '瀵煎笀id',
  `course_id` bigint(20) UNSIGNED DEFAULT NULL COMMENT '璇剧▼id',
  `user_id` bigint(20) UNSIGNED NOT NULL COMMENT '鍙戝竷鐢ㄦ埛id',
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '鏍囬',
  `images` varchar(2048) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '蹇冨緱鐓х墖锛屾渶澶?寮狅紝澶氬紶浠?,"闅斿紑',
  `content` varchar(2048) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '瀛︿範蹇冨緱/妗堜緥鎻忚堪',
  `liked` int(8) UNSIGNED DEFAULT '0' COMMENT '鐐硅禐鏁伴噺',
  `comments` int(8) UNSIGNED DEFAULT '0' COMMENT '璇勮鏁伴噺',
  `is_anonymous` tinyint(1) UNSIGNED DEFAULT '0' COMMENT '鏄惁鍖垮悕 0-鍚?1-鏄?,
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_talent_id` (`talent_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Compact;

-- ----------------------------
-- Records of tb_showcase
-- ----------------------------
INSERT INTO `tb_showcase` (`id`, `talent_id`, `course_id`, `user_id`, `title`, `images`, `content`, `liked`, `comments`, `is_anonymous`, `create_time`, `update_time`) VALUES
(1, 1, 1, 1, 'Java闈㈣瘯绐佸嚮鐝涔犲績寰?, '/images/talent-zhangsan.png,/images/talent-lisi.png', '鍙傚姞浜嗗紶涓夎€佸笀鐨凧ava闈㈣瘯绐佸嚮鐝紝鏀惰幏婊℃弧锛佽€佸笀璁茶В鐨勫ぇ鍘傞潰璇曟妧宸ч潪甯稿疄鐢紝鐗瑰埆鏄叧浜嶫VM鍜屽苟鍙戠紪绋嬬殑閮ㄥ垎锛岃鎴戝搴曞眰鍘熺悊鏈変簡鏇存繁鐨勭悊瑙ｃ€?, 50, 3, 0, NOW(), NOW()),
(2, 2, 3, 1, '鍓嶇鍏ㄦ爤寮€鍙戣绋嬩綋楠?, '/images/talent-lisi.png,/images/talent-zhangsan.png', '鏉庡洓鑰佸笀鐨勫墠绔绋嬮潪甯哥郴缁燂紝浠嶸ue3鍒癗ode.js锛屾瘡涓煡璇嗙偣閮借寰楀緢閫忓交銆傞」鐩疄鎴橀儴鍒嗚鎴戠湡姝ｆ帉鎻′簡鍏ㄦ爤寮€鍙戠殑娴佺▼銆?, 30, 2, 0, NOW(), NOW()),
(3, 4, 5, 1, '闆呮€濆彛璇彁鍗囨槑鏄?, '/images/talent-zhaoliu.png,/images/default-showcase.png', '璧靛叚鑰佸笀鐨勫彛璇櫔缁冮潪甯告湁閽堝鎬э紝绾犳浜嗘垜寰堝鍙戦煶闂锛岀瓟棰樻妧宸т篃寰堝疄鐢ㄣ€備粠6鍒嗘彁鍗囧埌浜?.5鍒嗭紒', 80, 4, 0, NOW(), NOW());

-- ----------------------------
-- Table structure for tb_showcase_comments
-- ----------------------------
DROP TABLE IF EXISTS `tb_showcase_comments`;
CREATE TABLE `tb_showcase_comments` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '涓婚敭',
  `user_id` bigint(20) UNSIGNED NOT NULL COMMENT '鐢ㄦ埛id',
  `showcase_id` bigint(20) UNSIGNED NOT NULL COMMENT '瀛︿範蹇冨緱id',
  `parent_id` bigint(20) UNSIGNED NOT NULL DEFAULT '0' COMMENT '鍏宠仈鐨?绾ц瘎璁篿d锛屽鏋滄槸涓€绾ц瘎璁猴紝鍒欏€间负0',
  `answer_id` bigint(20) UNSIGNED NOT NULL DEFAULT '0' COMMENT '鍥炲鐨勮瘎璁篿d',
  `content` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '鍥炲鐨勫唴瀹?,
  `liked` int(8) UNSIGNED DEFAULT '0' COMMENT '鐐硅禐鏁?,
  `status` tinyint(1) UNSIGNED DEFAULT '0' COMMENT '鐘舵€侊紝0锛氭甯革紝1锛氳涓炬姤锛?锛氱姝㈡煡鐪?,
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Compact;

-- ----------------------------
-- Records of tb_showcase_comments
-- ----------------------------
INSERT INTO `tb_showcase_comments` (`id`, `user_id`, `showcase_id`, `parent_id`, `answer_id`, `content`, `liked`, `status`, `create_time`, `update_time`) VALUES
(1, 2, 1, 0, 0, '鎴戜篃涓婅繃杩欓棬璇撅紝JVM 鍜屽苟鍙戦偅閮ㄥ垎纭疄璁插緱鐗瑰埆娓呮銆?, 6, 0, NOW(), NOW()),
(2, 3, 1, 0, 0, '寮犱笁鑰佸笀鐨勭畝鍘嗕慨鏀瑰缓璁篃寰堟湁甯姪锛岄潰璇曟柟鍚戜竴涓嬪氨鏄庣‘浜嗐€?, 4, 0, NOW(), NOW()),
(3, 5, 1, 0, 0, '鐪嬪畬浣犵殑蹇冨緱鎴戜篃鍑嗗鍘绘姤鍚嶈繖闂ㄨ浜嗐€?, 2, 0, NOW(), NOW()),
(4, 2, 2, 0, 0, '鏉庡洓鑰佸笀鐨勯」鐩疄鎴橀儴鍒嗗緢寮猴紝閫傚悎鎯冲仛浣滃搧闆嗙殑浜恒€?, 5, 0, NOW(), NOW()),
(5, 4, 2, 0, 0, '杩欓棬璇剧殑鍓嶅悗绔仈璋冭寰楀緢缁嗭紝璺熺潃鍋氫笅鏉ユ敹鑾峰緢澶с€?, 3, 0, NOW(), NOW()),
(6, 3, 3, 0, 0, '璧靛叚鑰佸笀绾犻煶鐪熺殑寰堢粏锛屾垜鐨勬祦鍒╁害涔熸彁鍗囦簡涓嶅皯銆?, 8, 0, NOW(), NOW()),
(7, 2, 3, 0, 0, '7.5 鍒嗙湡鐨勫帀瀹筹紝鎯崇煡閬撲綘涓昏缁冧簡澶氫箙锛?, 2, 0, NOW(), NOW()),
(8, 4, 3, 0, 0, '鍙ｈ闄粌鏈€鎬曟ā鏉垮寲锛岃繖浣嶈€佸笀鐨勫弽棣堝緢鏈夐拡瀵规€с€?, 3, 0, NOW(), NOW()),
(9, 5, 3, 0, 0, '鎴戣瘯鍚繃涓€鑺傦紝鍙戦煶鍜岄€昏緫妗嗘灦閮戒細涓€璧峰府浣犺皟鏁淬€?, 1, 0, NOW(), NOW());

-- ----------------------------
-- Table structure for tb_wallet
-- ----------------------------
DROP TABLE IF EXISTS `tb_wallet`;
CREATE TABLE `tb_wallet` (
  `user_id` bigint(20) UNSIGNED NOT NULL COMMENT '鐢ㄦ埛id',
  `balance` bigint(20) UNSIGNED DEFAULT '0' COMMENT '浣欓锛堝垎锛?,
  `frozen_amount` bigint(20) UNSIGNED DEFAULT '0' COMMENT '鍐荤粨閲戦锛堝垎锛?,
  `total_income` bigint(20) UNSIGNED DEFAULT '0' COMMENT '绱鏀跺叆锛堝垎锛?,
  `total_expend` bigint(20) UNSIGNED DEFAULT '0' COMMENT '绱鏀嚭锛堝垎锛?,
  `pay_password` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鏀粯瀵嗙爜',
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`user_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Compact;

-- ----------------------------
-- Table structure for tb_transaction
-- ----------------------------
DROP TABLE IF EXISTS `tb_transaction`;
CREATE TABLE `tb_transaction` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '涓婚敭',
  `user_id` bigint(20) UNSIGNED NOT NULL COMMENT '鐢ㄦ埛id',
  `type` tinyint(1) UNSIGNED NOT NULL COMMENT '浜ゆ槗绫诲瀷 1-鍏呭€?2-娑堣垂 3-鏀跺叆 4-鎻愮幇 5-閫€娆?,
  `amount` bigint(20) UNSIGNED NOT NULL COMMENT '浜ゆ槗閲戦锛堝垎锛?,
  `related_order_id` bigint(20) UNSIGNED DEFAULT NULL COMMENT '鍏宠仈璁㈠崟id',
  `balance_after` bigint(20) UNSIGNED NOT NULL COMMENT '浜ゆ槗鍚庝綑棰濓紙鍒嗭級',
  `status` tinyint(1) UNSIGNED DEFAULT '0' COMMENT '浜ゆ槗鐘舵€?0-澶勭悊涓?1-鎴愬姛 2-澶辫触',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '浜ゆ槗澶囨敞',
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Compact;

SET FOREIGN_KEY_CHECKS = 1;



