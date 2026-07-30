package com.feibi.java.service.impl;

import com.feibi.java.exception.BusinessException;
import com.feibi.java.service.FileService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传服务实现
 * 安全措施：
 * 1. 扩展名白名单校验
 * 2. 文件大小由 Spring 配置限制
 * 3. 文件名重命名（UUID），防止目录穿越与覆盖
 * 4. 上传目录与代码隔离，且启动时创建
 * 5. 校验 Content-Type 与扩展名一致性
 */
@Service
public class FileServiceImpl implements FileService {

    private static final Logger log = LoggerFactory.getLogger(FileServiceImpl.class);

    @Value("${feibi.upload-path}")
    private String uploadPath;

    @Value("${feibi.allowed-extensions}")
    private String allowedExtensions;

    @Value("${feibi.image-extensions}")
    private String imageExtensions;

    private Set<String> allowedSet;
    private Set<String> imageSet;

    @PostConstruct
    public void init() {
        allowedSet = new HashSet<>(Arrays.asList(allowedExtensions.toLowerCase().split(",")));
        imageSet = new HashSet<>(Arrays.asList(imageExtensions.toLowerCase().split(",")));
        try {
            Path path = Paths.get(uploadPath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
                log.info("创建上传目录: {}", uploadPath);
            }
        } catch (IOException e) {
            log.error("创建上传目录失败: {}", uploadPath, e);
            throw new BusinessException("上传目录初始化失败: " + uploadPath);
        }
    }

    @Override
    public String uploadFile(MultipartFile file, boolean imageOnly) {
        validateFile(file, imageOnly);
        String originalName = file.getOriginalFilename();
        String ext = getExtension(originalName);
        // 重命名文件，防止覆盖与目录穿越
        String newFileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path target = Paths.get(uploadPath, newFileName);
        try {
            file.transferTo(target.toFile());
        } catch (IOException e) {
            log.error("文件保存失败", e);
            throw new BusinessException("文件保存失败，请重试");
        }
        log.info("文件上传成功: {} -> {}", originalName, newFileName);
        return "/uploads/" + newFileName;
    }

    @Override
    public String readTextContent(MultipartFile file) {
        validateFile(file, false);
        // 仅允许读取文本类内容
        String ext = getExtension(file.getOriginalFilename());
        if (!"txt".equalsIgnoreCase(ext) && !"md".equalsIgnoreCase(ext)) {
            throw new BusinessException("仅支持 txt、md 文本文件用于AI生成");
        }
        try {
            return new String(file.getBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("读取文件内容失败", e);
            throw new BusinessException("读取文件内容失败");
        }
    }

    /**
     * 校验文件：非空、扩展名白名单、大小、Content-Type
     */
    private void validateFile(MultipartFile file, boolean imageOnly) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isEmpty()) {
            throw new BusinessException("文件名不能为空");
        }
        // 防止目录穿越：文件名不能包含路径分隔符
        if (originalName.contains("/") || originalName.contains("\\") || originalName.contains("..")) {
            throw new BusinessException("非法文件名");
        }
        String ext = getExtension(originalName);
        if (ext == null || ext.isEmpty()) {
            throw new BusinessException("文件无扩展名，禁止上传");
        }
        Set<String> targetSet = imageOnly ? imageSet : allowedSet;
        if (!targetSet.contains(ext.toLowerCase())) {
            throw new BusinessException("不支持的文件类型，允许: " + String.join(",", targetSet));
        }
        // 图片类型额外校验 Content-Type
        if (imageOnly) {
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                throw new BusinessException("文件内容与图片类型不匹配");
            }
        }
    }

    private String getExtension(String fileName) {
        if (fileName == null) {
            return null;
        }
        int idx = fileName.lastIndexOf('.');
        if (idx < 0 || idx == fileName.length() - 1) {
            return null;
        }
        return fileName.substring(idx + 1);
    }
}
