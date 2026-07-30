package com.feibi.java.service;

import com.feibi.java.dto.AiGenerateResultDTO;
import org.springframework.web.multipart.MultipartFile;

public interface AiGenerateService {

    /** AI 功能是否可用（环境变量是否配置） */
    boolean isAiEnabled();

    /** 根据上传文件生成题目并入库 */
    AiGenerateResultDTO generateAndSave(MultipartFile file);
}
