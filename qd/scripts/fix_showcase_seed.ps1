$path = 'D:\mycode\skillshare\skillshare\src\main\resources\db\skillshare_with_data.sql'
$lines = [System.Collections.Generic.List[string]](Get-Content -Path $path)

$start = -1
$end = -1
for ($i = 0; $i -lt $lines.Count; $i++) {
    if ($lines[$i] -eq '-- Records of tb_showcase_comments') {
        $start = $i
        continue
    }
    if ($start -ge 0 -and $lines[$i] -eq '-- Table structure for tb_wallet') {
        $end = $i
        break
    }
}

if ($start -lt 0 -or $end -lt 0) {
    throw 'Could not locate tb_showcase_comments block.'
}

$newBlockText = @'
-- Records of tb_showcase_comments
-- ----------------------------
INSERT INTO `tb_showcase_comments` (`id`, `user_id`, `showcase_id`, `parent_id`, `answer_id`, `content`, `liked`, `status`, `create_time`, `update_time`) VALUES
(1, 2, 1, 0, 0, '我也上过这门课，JVM 和并发那部分确实讲得特别清楚。', 6, 0, NOW(), NOW()),
(2, 3, 1, 0, 0, '张三老师的简历修改建议也很有帮助，面试方向一下就明确了。', 4, 0, NOW(), NOW()),
(3, 5, 1, 0, 0, '看完你的心得我也准备去报名这门课了。', 2, 0, NOW(), NOW()),
(4, 2, 2, 0, 0, '李四老师的项目实战部分很强，适合想做作品集的人。', 5, 0, NOW(), NOW()),
(5, 4, 2, 0, 0, '这门课的前后端联调讲得很细，跟着做下来收获很大。', 3, 0, NOW(), NOW()),
(6, 3, 3, 0, 0, '赵六老师纠音真的很细，我的流利度也提升了不少。', 8, 0, NOW(), NOW()),
(7, 2, 3, 0, 0, '7.5 分真的厉害，想知道你主要练了多久？', 2, 0, NOW(), NOW()),
(8, 4, 3, 0, 0, '口语陪练最怕模板化，这位老师的反馈很有针对性。', 3, 0, NOW(), NOW()),
(9, 5, 3, 0, 0, '我试听过一节，发音和逻辑框架都会一起帮你调整。', 1, 0, NOW(), NOW());

-- ----------------------------
'@

$newBlock = [string[]]($newBlockText -split "`r?`n")

$removeCount = $end - $start
$lines.RemoveRange($start, $removeCount)
$lines.InsertRange($start, $newBlock)

Set-Content -Path $path -Value $lines -Encoding UTF8
