package com.feibi.java.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.feibi.java.dto.WrongBookItemDTO;
import com.feibi.java.entity.Category;
import com.feibi.java.entity.Question;
import com.feibi.java.entity.WrongBook;
import com.feibi.java.entity.WrongBookGuest;
import com.feibi.java.exception.BusinessException;
import com.feibi.java.mapper.CategoryMapper;
import com.feibi.java.mapper.QuestionMapper;
import com.feibi.java.mapper.WrongBookGuestMapper;
import com.feibi.java.mapper.WrongBookMapper;
import com.feibi.java.security.SecurityUtils;
import com.feibi.java.service.WrongBookService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 错题集服务实现
 * - 管理员登录后：错题存数据库 wrong_book 表（按 adminId）
 * - 游客未登录：错题存数据库 wrong_book_guest 表（按 UUID）
 * 通过 SecurityUtils 判断当前身份自动路由
 * 
 * 游客 UUID 由前端生成并存储在浏览器 LocalStorage，
 * 通过请求头 X-Guest-UUID 或参数 guestUuid 传递。
 */
@Service
public class WrongBookServiceImpl implements WrongBookService {

    private final WrongBookMapper wrongBookMapper;
    private final WrongBookGuestMapper wrongBookGuestMapper;
    private final QuestionMapper questionMapper;
    private final CategoryMapper categoryMapper;

    // 游客标识：优先从请求头读取，兼容 URL 参数
    private static final String GUEST_UUID_HEADER = "X-Guest-UUID";
    private static final String GUEST_UUID_PARAM = "guestUuid";

    public WrongBookServiceImpl(WrongBookMapper wrongBookMapper,
                                WrongBookGuestMapper wrongBookGuestMapper,
                                QuestionMapper questionMapper,
                                CategoryMapper categoryMapper) {
        this.wrongBookMapper = wrongBookMapper;
        this.wrongBookGuestMapper = wrongBookGuestMapper;
        this.questionMapper = questionMapper;
        this.categoryMapper = categoryMapper;
    }

    // ==================== 公开接口 ====================

    @Override
    public List<WrongBookItemDTO> listWrongBook(HttpServletRequest request) {
        if (SecurityUtils.isAdminLoggedIn()) {
            return listAdminWrongBook(SecurityUtils.getCurrentAdminId());
        }
        String guestUuid = resolveGuestUuid(request);
        if (guestUuid == null) {
            return Collections.emptyList();
        }
        return listGuestWrongBook(guestUuid);
    }

    @Override
    public int countWrongBook(HttpServletRequest request) {
        if (SecurityUtils.isAdminLoggedIn()) {
            Long count = wrongBookMapper.selectCount(
                    new LambdaQueryWrapper<WrongBook>()
                            .eq(WrongBook::getAdminId, SecurityUtils.getCurrentAdminId()));
            return count == null ? 0 : count.intValue();
        }
        String guestUuid = resolveGuestUuid(request);
        if (guestUuid == null) {
            return 0;
        }
        Long count = wrongBookGuestMapper.selectCount(
                new LambdaQueryWrapper<WrongBookGuest>()
                        .eq(WrongBookGuest::getGuestUuid, guestUuid));
        return count == null ? 0 : count.intValue();
    }

    @Override
    public void addWrongQuestion(HttpServletRequest request, HttpServletResponse response, Long questionId) {
        if (questionId == null || questionId <= 0) {
            throw new BusinessException("题目ID非法");
        }
        // 校验题目存在
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new BusinessException("题目不存在");
        }
        if (SecurityUtils.isAdminLoggedIn()) {
            addAdminWrongQuestion(SecurityUtils.getCurrentAdminId(), questionId);
        } else {
            String guestUuid = resolveGuestUuid(request);
            if (guestUuid == null) {
                throw new BusinessException("游客标识缺失");
            }
            addGuestWrongQuestion(guestUuid, questionId);
        }
    }

    @Override
    public void removeWrongQuestion(HttpServletRequest request, HttpServletResponse response, Long questionId) {
        if (questionId == null || questionId <= 0) {
            throw new BusinessException("题目ID非法");
        }
        if (SecurityUtils.isAdminLoggedIn()) {
            wrongBookMapper.delete(new LambdaQueryWrapper<WrongBook>()
                    .eq(WrongBook::getAdminId, SecurityUtils.getCurrentAdminId())
                    .eq(WrongBook::getQuestionId, questionId));
        } else {
            String guestUuid = resolveGuestUuid(request);
            if (guestUuid == null) return;
            wrongBookGuestMapper.delete(new LambdaQueryWrapper<WrongBookGuest>()
                    .eq(WrongBookGuest::getGuestUuid, guestUuid)
                    .eq(WrongBookGuest::getQuestionId, questionId));
        }
    }

    @Override
    public void clearWrongBook(HttpServletRequest request, HttpServletResponse response) {
        if (SecurityUtils.isAdminLoggedIn()) {
            wrongBookMapper.delete(new LambdaQueryWrapper<WrongBook>()
                    .eq(WrongBook::getAdminId, SecurityUtils.getCurrentAdminId()));
        } else {
            String guestUuid = resolveGuestUuid(request);
            if (guestUuid == null) return;
            wrongBookGuestMapper.delete(new LambdaQueryWrapper<WrongBookGuest>()
                    .eq(WrongBookGuest::getGuestUuid, guestUuid));
        }
    }

    // ==================== 管理员错题集（数据库） ====================

    private List<WrongBookItemDTO> listAdminWrongBook(Long adminId) {
        List<WrongBook> records = wrongBookMapper.selectList(
                new LambdaQueryWrapper<WrongBook>()
                        .eq(WrongBook::getAdminId, adminId)
                        .orderByDesc(WrongBook::getCreateTime));
        if (records.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> questionIds = records.stream()
                .map(WrongBook::getQuestionId).collect(Collectors.toList());
        return buildItems(records, questionIds, null);
    }

    private void addAdminWrongQuestion(Long adminId, Long questionId) {
        Long exists = wrongBookMapper.selectCount(
                new LambdaQueryWrapper<WrongBook>()
                        .eq(WrongBook::getAdminId, adminId)
                        .eq(WrongBook::getQuestionId, questionId));
        if (exists != null && exists > 0) {
            return;
        }
        WrongBook wb = new WrongBook();
        wb.setAdminId(adminId);
        wb.setQuestionId(questionId);
        wrongBookMapper.insert(wb);
    }

    // ==================== 游客错题集（数据库，按 UUID 隔离） ====================

    private List<WrongBookItemDTO> listGuestWrongBook(String guestUuid) {
        List<WrongBookGuest> records = wrongBookGuestMapper.selectList(
                new LambdaQueryWrapper<WrongBookGuest>()
                        .eq(WrongBookGuest::getGuestUuid, guestUuid)
                        .orderByDesc(WrongBookGuest::getCreateTime));
        if (records.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> questionIds = records.stream()
                .map(WrongBookGuest::getQuestionId).collect(Collectors.toList());
        return buildItems(records, questionIds, guestUuid);
    }

    private void addGuestWrongQuestion(String guestUuid, Long questionId) {
        Long exists = wrongBookGuestMapper.selectCount(
                new LambdaQueryWrapper<WrongBookGuest>()
                        .eq(WrongBookGuest::getGuestUuid, guestUuid)
                        .eq(WrongBookGuest::getQuestionId, questionId));
        if (exists != null && exists > 0) {
            return;
        }
        WrongBookGuest wb = new WrongBookGuest();
        wb.setGuestUuid(guestUuid);
        wb.setQuestionId(questionId);
        wrongBookGuestMapper.insert(wb);
    }

    // ==================== 公共构建方法 ====================

    private List<WrongBookItemDTO> buildItems(List<?> records, List<Long> questionIds, String guestUuid) {
        List<Question> questions = questionMapper.selectBatchIds(questionIds);
        Map<Long, Question> questionMap = questions.stream()
                .collect(Collectors.toMap(Question::getId, q -> q, (a, b) -> a));
        List<Category> categories = categoryMapper.selectList(null);
        Map<Long, String> categoryNameMap = categories.stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        List<WrongBookItemDTO> items = new ArrayList<>();
        for (Object record : records) {
            Long questionId;
            LocalDateTime createTime;
            if (record instanceof WrongBook wb) {
                questionId = wb.getQuestionId();
                createTime = wb.getCreateTime();
            } else if (record instanceof WrongBookGuest wbg) {
                questionId = wbg.getQuestionId();
                createTime = wbg.getCreateTime();
            } else {
                continue;
            }
            Question q = questionMap.get(questionId);
            if (q != null) {
                WrongBookItemDTO item = toItem(questionId, q);
                item.setCreateTime(createTime);
                item.setCategoryName(categoryNameMap.get(q.getCategoryId()));
                items.add(item);
            }
        }
        return items;
    }

    private WrongBookItemDTO toItem(Long questionId, Question q) {
        WrongBookItemDTO item = new WrongBookItemDTO();
        item.setWrongId(questionId);
        item.setQuestionId(q.getId());
        item.setTitle(q.getTitle());
        item.setAnswer(q.getAnswer());
        item.setImageUrl(q.getImageUrl());
        item.setCategoryId(q.getCategoryId());
        return item;
    }

    // ==================== 游客 UUID 解析 ====================

    /**
     * 从请求中解析游客 UUID
     * 优先级：请求头 X-Guest-UUID > URL 参数 guestUuid
     */
    private String resolveGuestUuid(HttpServletRequest request) {
        String uuid = request.getHeader(GUEST_UUID_HEADER);
        if (uuid != null && !uuid.isEmpty()) {
            return uuid;
        }
        uuid = request.getParameter(GUEST_UUID_PARAM);
        if (uuid != null && !uuid.isEmpty()) {
            return uuid;
        }
        return null;
    }
}
