package com.feibi.java.common;

/**
 * 系统常量
 */
public final class Constants {

    private Constants() {}

    /** 错题集 Cookie 名称 */
    public static final String WRONG_BOOK_COOKIE = "feibi_wrong_book";

    /** 错题集 Cookie 中题目ID分隔符 */
    public static final String WRONG_BOOK_SEPARATOR = ",";

    /** 错题集 Cookie 最大长度（防止超长 Cookie） */
    public static final int WRONG_BOOK_MAX_SIZE = 2000;

    /** 管理员角色标识 */
    public static final String ROLE_ADMIN = "ROLE_ADMIN";

    /** 默认管理员用户名 */
    public static final String DEFAULT_ADMIN_USERNAME = "admin";

    /** 默认管理员密码（仅用于首次初始化） */
    public static final String DEFAULT_ADMIN_PASSWORD = "lgt0913";

    /** SQL 中默认管理员占位密码，应用启动时自动替换为 BCrypt */
    public static final String INIT_PLACEHOLDER = "INIT_BY_APPLICATION";

    /** DeepSeek API Key 环境变量名 */
    public static final String DEEPSEEK_API_KEY_ENV = "DEEPSEEK_API_KEY";

    /** DeepSeek 接口地址 */
    public static final String DEEPSEEK_API_URL = "https://api.deepseek.com/chat/completions";

    /** DeepSeek 模型名称 */
    public static final String DEEPSEEK_MODEL = "deepseek-chat";
}
