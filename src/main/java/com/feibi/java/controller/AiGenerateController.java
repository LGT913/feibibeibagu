package com.feibi.java.controller;

import com.feibi.java.common.Result;
import com.feibi.java.dto.AiGenerateResultDTO;
import com.feibi.java.exception.BusinessException;
import com.feibi.java.service.AiGenerateService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * AI 生成题目接口（管理员）
 * 仅在配置 DEEPSEEK_API_KEY 环境变量时可用
 */
@RestController
@RequestMapping("/api/admin/ai-generate")
public class AiGenerateController {

    private final AiGenerateService aiGenerateService;

    public AiGenerateController(AiGenerateService aiGenerateService) {
        this.aiGenerateService = aiGenerateService;
    }

    /**
     * 检测 AI 功能是否可用
     */
    @GetMapping("/status")
    public Result<Boolean> status() {
        return Result.success(aiGenerateService.isAiEnabled());
    }

    /**
     * 上传文件并生成题目
     */
    @PostMapping("/generate")
    public Result<AiGenerateResultDTO> generate(@RequestParam("file") MultipartFile file) {
        if (!aiGenerateService.isAiEnabled()) {
            throw new BusinessException("AI 功能未启用，请配置 DEEPSEEK_API_KEY 环境变量");
        }
        AiGenerateResultDTO result = aiGenerateService.generateAndSave(file);
        return Result.success(result.getMessage(), result);
    }
}
