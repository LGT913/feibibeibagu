package com.feibi.java.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.feibi.java.common.Constants;
import com.feibi.java.dto.AiQuestionDTO;
import com.feibi.java.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * DeepSeek 大模型调用工具
 * 1. API Key 从环境变量 DEEPSEEK_API_KEY 读取，禁止硬编码
 * 2. 使用官方 OpenAI 兼容接口
 * 3. 网络异常、接口异常做捕获并返回友好提示
 */
@Component
public class DeepSeekUtil {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekUtil.class);

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 固定 prompt：生成 Java 后端秋招面试题，区分三类，输出结构化 JSON
     */
    private static final String FIXED_PROMPT =
            "根据提供的技术文档内容，生成Java后端秋招面试题，区分概念题/场景题/项目深挖题，" +
            "输出结构化JSON，包含题目、题目分类。";

    /**
     * 系统提示：约束输出格式
     */
    private static final String SYSTEM_PROMPT =
            "你是Java后端面试题生成助手。请严格输出JSON格式：" +
            "{\"questions\":[{\"title\":\"题目\",\"answer\":\"参考答案\",\"category\":\"分类名称\"}]}。" +
            "category 字段只能是以下之一：Java概念题、场景面试题、bug修复提问、项目设计思路提问、代码编写类面试题。" +
            "不要输出JSON以外的任何内容。";

    /**
     * 判断 API Key 是否可用（环境变量是否存在且非空）
     * 不可用时隐藏 AI 生成功能
     */
    public boolean isApiKeyAvailable() {
        String key = System.getenv(Constants.DEEPSEEK_API_KEY_ENV);
        return key != null && !key.trim().isEmpty();
    }

    /**
     * 调用 DeepSeek 生成面试题
     *
     * @param documentContent 上传文件解析出的文本内容
     * @return 生成的题目列表
     */
    public List<AiQuestionDTO> generateQuestions(String documentContent) {
        if (!isApiKeyAvailable()) {
            throw new BusinessException("AI 功能未启用：未配置 DEEPSEEK_API_KEY 环境变量");
        }
        if (documentContent == null || documentContent.trim().isEmpty()) {
            throw new BusinessException("文件内容为空，无法生成题目");
        }
        // 限制输入长度，防止超长文本
        String content = documentContent.length() > 8000
                ? documentContent.substring(0, 8000) : documentContent;

        String apiKey = System.getenv(Constants.DEEPSEEK_API_KEY_ENV);
        String requestBody = buildRequestBody(content);

        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) URI.create(Constants.DEEPSEEK_API_URL).toURL().openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(60000);
            conn.setDoOutput(true);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(requestBody.getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            String response = readStream(code == 200 ? conn.getInputStream() : conn.getErrorStream());

            if (code != 200) {
                log.error("DeepSeek 接口返回非200: code={}, body={}", code, response);
                throw new BusinessException("AI 接口调用失败（HTTP " + code + "），请稍后重试");
            }

            return parseResponse(response);
        } catch (BusinessException e) {
            throw e;
        } catch (java.net.SocketTimeoutException e) {
            log.error("DeepSeek 接口调用超时", e);
            throw new BusinessException("AI 接口响应超时，请稍后重试");
        } catch (IOException e) {
            log.error("DeepSeek 接口调用异常", e);
            throw new BusinessException("AI 接口网络异常，请检查网络后重试");
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * 构造请求体
     */
    private String buildRequestBody(String content) {
        // 拼接 user message：固定 prompt + 文档内容
        String userMessage = FIXED_PROMPT + "\n\n技术文档内容：\n" + content;
        try {
            // 手动构造 JSON，避免转义问题
            var node = MAPPER.createObjectNode();
            node.put("model", Constants.DEEPSEEK_MODEL);
            node.put("temperature", 0.7);
            node.put("max_tokens", 4096);
            node.putObject("response_format").put("type", "json_object");
            var messages = node.putArray("messages");
            var sysMsg = messages.addObject();
            sysMsg.put("role", "system");
            sysMsg.put("content", SYSTEM_PROMPT);
            var userMsg = messages.addObject();
            userMsg.put("role", "user");
            userMsg.put("content", userMessage);
            return MAPPER.writeValueAsString(node);
        } catch (Exception e) {
            throw new BusinessException("构造 AI 请求失败");
        }
    }

    /**
     * 解析 DeepSeek 返回结果
     */
    private List<AiQuestionDTO> parseResponse(String response) {
        try {
            JsonNode root = MAPPER.readTree(response);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.isEmpty()) {
                throw new BusinessException("AI 返回内容为空");
            }
            String content = choices.get(0).path("message").path("content").asText("");
            if (content.isEmpty()) {
                throw new BusinessException("AI 返回内容为空");
            }
            // content 是 JSON 字符串，再次解析
            JsonNode contentNode = MAPPER.readTree(content);
            JsonNode questions = contentNode.path("questions");
            if (!questions.isArray() || questions.isEmpty()) {
                throw new BusinessException("AI 未生成有效题目");
            }
            List<AiQuestionDTO> list = new ArrayList<>();
            for (JsonNode q : questions) {
                AiQuestionDTO dto = new AiQuestionDTO();
                dto.setTitle(q.path("title").asText("").trim());
                dto.setAnswer(q.path("answer").asText("").trim());
                dto.setCategory(q.path("category").asText("").trim());
                if (!dto.getTitle().isEmpty()) {
                    list.add(dto);
                }
            }
            if (list.isEmpty()) {
                throw new BusinessException("AI 生成的题目内容为空");
            }
            return list;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("解析 AI 返回结果失败: {}", response, e);
            throw new BusinessException("AI 返回结果解析失败，请重试");
        }
    }

    private String readStream(java.io.InputStream is) throws IOException {
        if (is == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }
}
