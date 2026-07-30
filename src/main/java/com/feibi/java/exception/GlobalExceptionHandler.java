package com.feibi.java.exception;

import com.feibi.java.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * 全局异常处理器
 * 1. 业务异常返回统一 JSON
 * 2. 参数校验异常返回具体字段错误
 * 3. 文件上传超限友好提示
 * 4. 权限不足跳转登录或返回 403
 * 5. 兜底异常返回统一错误信息，避免泄露堆栈
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(BusinessException e, HttpServletRequest request) {
        log.warn("业务异常: {} | uri={}", e.getMessage(), request.getRequestURI());
        return Result.error(e.getCode(), e.getMessage());
    }

    /**
     * 参数校验异常（@RequestBody @Valid）
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        log.warn("参数校验失败: {}", msg);
        return Result.error(400, msg);
    }

    /**
     * 参数绑定异常（表单）
     */
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBind(BindException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        log.warn("参数绑定失败: {}", msg);
        return Result.error(400, msg);
    }

    /**
     * 文件上传超限
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleUploadSize(MaxUploadSizeExceededException e) {
        log.warn("文件上传超限: {}", e.getMessage());
        return Result.error(400, "上传文件过大，请压缩后重试（单文件最大10MB）");
    }

    /**
     * 请求方法不支持
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<Void> handleMethod(HttpRequestMethodNotSupportedException e) {
        log.warn("请求方法不支持: {}", e.getMessage());
        return Result.error(405, "请求方法不支持");
    }

    /**
     * 静态资源不存在（过滤Chrome自动探测请求，屏蔽垃圾错误日志）
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public Result<Void> handleNoResourceFound(NoResourceFoundException e, HttpServletRequest request) {
        String uri = request.getRequestURI();
        // Chrome调试探测、浏览器图标请求，静默处理，不输出日志
        if (uri.startsWith("/.well-known/") || "/favicon.ico".equals(uri)) {
            return Result.error(404, "资源不存在");
        }
        log.warn("静态资源不存在 uri={}", uri);
        return Result.error(404, "资源不存在");
    }

    /**
     * 权限不足
     */
    @ExceptionHandler(AccessDeniedException.class)
    public Object handleAccessDenied(AccessDeniedException e, HttpServletRequest request) {
        log.warn("权限不足: {} | uri={}", e.getMessage(), request.getRequestURI());
        // AJAX 请求返回 JSON，普通请求跳转登录页
        String requestedWith = request.getHeader("X-Requested-With");
        if ("XMLHttpRequest".equals(requestedWith)) {
            return Result.error(403, "权限不足，请使用管理员账号登录");
        }
        return new ModelAndView("redirect:/login?forbidden");
    }

    /**
     * 兜底异常：不向前端暴露堆栈
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e, HttpServletRequest request) {
        // 防止部分异常无法被NoResourceFound捕获，双重兜底过滤
        String uri = request.getRequestURI();
        if (uri.startsWith("/.well-known/") || "/favicon.ico".equals(uri)) {
            return Result.error(404, "资源不存在");
        }
        log.error("系统异常: uri={}", request.getRequestURI(), e);
        return Result.error(500, "系统繁忙，请稍后重试");
    }
}