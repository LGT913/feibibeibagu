package com.feibi.java.service;

import com.feibi.java.dto.WrongBookItemDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

public interface WrongBookService {

    /** 获取错题集列表（自动区分游客/管理员） */
    List<WrongBookItemDTO> listWrongBook(HttpServletRequest request);

    /** 获取错题数量 */
    int countWrongBook(HttpServletRequest request);

    /** 加入错题集 */
    void addWrongQuestion(HttpServletRequest request, HttpServletResponse response, Long questionId);

    /** 从错题集移除 */
    void removeWrongQuestion(HttpServletRequest request, HttpServletResponse response, Long questionId);

    /** 清空错题集 */
    void clearWrongBook(HttpServletRequest request, HttpServletResponse response);
}
