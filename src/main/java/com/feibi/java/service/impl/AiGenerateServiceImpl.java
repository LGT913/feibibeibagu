package com.feibi.java.service.impl;

import com.feibi.java.dto.AiGenerateResultDTO;
import com.feibi.java.dto.AiQuestionDTO;
import com.feibi.java.entity.Category;
import com.feibi.java.entity.Question;
import com.feibi.java.mapper.CategoryMapper;
import com.feibi.java.mapper.QuestionMapper;
import com.feibi.java.service.AiGenerateService;
import com.feibi.java.service.FileService;
import com.feibi.java.util.DeepSeekUtil;
import com.feibi.java.util.XssCleanUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 生成题目服务实现
 * 流程：读取文件 → 调用 DeepSeek → 匹配分类 → 批量入库
 * 异常友好提示，单题失败不影响其他题目
 */
@Service
public class AiGenerateServiceImpl implements AiGenerateService {

    private static final Logger log = LoggerFactory.getLogger(AiGenerateServiceImpl.class);

    private final DeepSeekUtil deepSeekUtil;
    private final FileService fileService;
    private final QuestionMapper questionMapper;
    private final CategoryMapper categoryMapper;

    public AiGenerateServiceImpl(DeepSeekUtil deepSeekUtil,
                                 FileService fileService,
                                 QuestionMapper questionMapper,
                                 CategoryMapper categoryMapper) {
        this.deepSeekUtil = deepSeekUtil;
        this.fileService = fileService;
        this.questionMapper = questionMapper;
        this.categoryMapper = categoryMapper;
    }

    @Override
    public boolean isAiEnabled() {
        return deepSeekUtil.isApiKeyAvailable();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AiGenerateResultDTO generateAndSave(MultipartFile file) {
        AiGenerateResultDTO result = new AiGenerateResultDTO();
        // 1. 读取文件内容
        String content = fileService.readTextContent(file);
        // 2. 调用 DeepSeek 生成题目
        List<AiQuestionDTO> aiQuestions = deepSeekUtil.generateQuestions(content);
        // 3. 构建分类名称→ID 映射
        Map<String, Long> categoryNameMap = buildCategoryNameMap();
        // 4. 逐题入库，单题失败跳过
        int saved = 0, failed = 0;
        StringBuilder failReason = new StringBuilder();
        for (AiQuestionDTO ai : aiQuestions) {
            try {
                Long categoryId = matchCategory(ai.getCategory(), categoryNameMap);
                Question question = new Question();
                question.setCategoryId(categoryId);
                question.setTitle(XssCleanUtil.clean(ai.getTitle()));
                question.setAnswer(XssCleanUtil.cleanText(ai.getAnswer()));
                questionMapper.insert(question);
                saved++;
            } catch (Exception e) {
                log.warn("AI题目入库失败: title={}, reason={}", ai.getTitle(), e.getMessage());
                failed++;
                if (failReason.length() > 0) failReason.append("; ");
                failReason.append(e.getMessage());
            }
        }
        result.setQuestions(aiQuestions);
        result.setSavedCount(saved);
        result.setFailedCount(failed);
        result.setMessage(String.format("AI生成 %d 题，成功入库 %d 题，失败 %d 题",
                aiQuestions.size(), saved, failed));
        return result;
    }

    /**
     * 匹配分类：优先精确匹配，其次包含匹配，最后用默认分类
     */
    private Long matchCategory(String categoryName, Map<String, Long> categoryNameMap) {
        if (categoryName == null || categoryName.trim().isEmpty()) {
            return getDefaultCategory(categoryNameMap);
        }
        String name = categoryName.trim();
        // 精确匹配
        if (categoryNameMap.containsKey(name)) {
            return categoryNameMap.get(name);
        }
        // 包含匹配（如 AI 返回 "概念题" 包含在 "Java概念题"）
        for (Map.Entry<String, Long> entry : categoryNameMap.entrySet()) {
            if (entry.getKey().contains(name) || name.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return getDefaultCategory(categoryNameMap);
    }

    private Long getDefaultCategory(Map<String, Long> categoryNameMap) {
        Long id = categoryNameMap.get("Java概念题");
        if (id != null) return id;
        // 兜底：取第一个
        return categoryNameMap.values().stream().findFirst().orElse(null);
    }

    private Map<String, Long> buildCategoryNameMap() {
        List<Category> categories = categoryMapper.selectList(null);
        Map<String, Long> map = new HashMap<>();
        for (Category c : categories) {
            map.put(c.getName(), c.getId());
        }
        return map;
    }
}
