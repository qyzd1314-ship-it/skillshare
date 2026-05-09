package com.skillshare.controller;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.skillshare.dto.Result;
import com.skillshare.utils.SystemConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("upload")
public class UploadController {

    @PostMapping("blog")
    public Result uploadImage(@RequestParam("file") MultipartFile image) {
        try {
            // 获取原始文件名称
            String originalFilename = image.getOriginalFilename();
            // 生成新文件名
            String fileName = createNewFileName(originalFilename);
            // 保存文件
            image.transferTo(new File(SystemConstants.IMAGE_UPLOAD_DIR, fileName));
            // 返回结果
            log.debug("文件上传成功，{}", fileName);
            return Result.ok(fileName);
        } catch (IOException e) {
            throw new RuntimeException("文件上传失败", e);
        }
    }

    @GetMapping("/blog/delete")
    public Result deleteBlogImg(@RequestParam("name") String filename) {
        String normalized = normalizeRelativePath(filename);
        if (normalized == null) {
            return Result.fail("错误的文件名称");
        }
        File file = new File(SystemConstants.IMAGE_UPLOAD_DIR, normalized);
        if (file.isDirectory()) {
            return Result.fail("错误的文件名称");
        }
        // 防止路径穿越：必须落在上传根目录下
        try {
            File root = new File(SystemConstants.IMAGE_UPLOAD_DIR).getCanonicalFile();
            File target = file.getCanonicalFile();
            if (!target.getPath().startsWith(root.getPath() + File.separator)) {
                return Result.fail("错误的文件名称");
            }
        } catch (IOException e) {
            return Result.fail("错误的文件名称");
        }
        FileUtil.del(file);
        return Result.ok();
    }

    private String createNewFileName(String originalFilename) {
        // 获取后缀
        String suffix = StrUtil.subAfter(originalFilename, ".", true);
        // 生成目录
        String name = UUID.randomUUID().toString();
        int hash = name.hashCode();
        int d1 = hash & 0xF;
        int d2 = (hash >> 4) & 0xF;
        // 判断目录是否存在
        // 注意：不要以 / 开头，避免 Windows 下被当成根目录路径而忽略父目录
        File dir = new File(SystemConstants.IMAGE_UPLOAD_DIR, StrUtil.format("blogs/{}/{}", d1, d2));
        if (!dir.exists()) {
            dir.mkdirs();
        }
        // 生成文件名
        return StrUtil.format("blogs/{}/{}/{}.{}", d1, d2, name, suffix);
    }

    /**
     * 只允许删除 upload 根目录下的相对路径；兼容历史返回值带前导 / 的情况。
     */
    private String normalizeRelativePath(String path) {
        if (StrUtil.isBlank(path)) {
            return null;
        }
        String p = path.trim().replace('\\', '/');
        while (p.startsWith("/")) {
            p = p.substring(1);
        }
        // 禁止目录穿越与绝对盘符
        if (p.contains("..") || p.contains(":")) {
            return null;
        }
        // 限制只能在 blogs 目录下
        if (!p.startsWith("blogs/")) {
            return null;
        }
        return p;
    }
}
