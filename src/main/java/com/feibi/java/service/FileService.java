package com.feibi.java.service;

import org.springframework.web.multipart.MultipartFile;

public interface FileService {

    /**
     * 上传文件（文本/Markdown/图片通用）
     * @param file      上传的文件
     * @param imageOnly 是否仅允许图片
     * @return 文件访问URL（相对路径，如 /uploads/xxx.txt）
     */
    String uploadFile(MultipartFile file, boolean imageOnly);

    /**
     * 读取文本/Markdown文件内容
     */
    String readTextContent(MultipartFile file);
}
