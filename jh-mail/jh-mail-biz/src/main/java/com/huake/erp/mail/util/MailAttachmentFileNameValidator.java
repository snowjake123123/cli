package com.huake.erp.mail.util;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.error.MailErrorCode;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 邮件附件文件名校验工具。
 * <p>
 * 校验规则与前端保持一致：
 * 1. 长度不超过 255 个字符；
 * 2. 不能包含禁用字符 {@code / \ < > : " | ? *}；
 * 3. 文件名不能以空格开头或结尾；
 * 4. 文件名不能以句点 {@code .} 结尾；
 * 5. 不能是 Windows 保留设备名（不区分大小写）：CON、PRN、AUX、NUL、COM1-COM9、LPT1-LPT9。
 * 仅当去掉扩展名后的主名完全等于保留名时才拦截（如 con.pdf / CON.pdf / Con.pdf 均拦截，CONFIG.pdf / CONTRACT.pdf 合法）。
 * </p>
 */
public final class MailAttachmentFileNameValidator {

    private MailAttachmentFileNameValidator() {
    }

    private static final int MAX_LENGTH = 255;

    private static final Set<String> WINDOWS_RESERVED_NAMES = new HashSet<>(Arrays.asList(
            "CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9"
    ));

    /**
     * 校验附件名称合法性，不合法抛出 {@link ServiceException}（提示文案与前端一致）。
     *
     * @param fileName 待校验的文件名（业务外部文件名 objFileName）
     */
    public static void validate(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new ServiceException(MailErrorCode.MAIL_ATTACHMENT_NAME_INVALID);
        }
        if (fileName.length() > MAX_LENGTH) {
            throw new ServiceException(MailErrorCode.MAIL_ATTACHMENT_NAME_INVALID);
        }
        // 首尾空格
        if (Character.isWhitespace(fileName.charAt(0))
                || Character.isWhitespace(fileName.charAt(fileName.length() - 1))) {
            throw new ServiceException(MailErrorCode.MAIL_ATTACHMENT_NAME_INVALID);
        }
        // 结尾句点
        if (fileName.endsWith(".")) {
            throw new ServiceException(MailErrorCode.MAIL_ATTACHMENT_NAME_INVALID);
        }
        // 禁用字符
        if (fileName.matches(".*[/\\\\<>:\"|?*].*")) {
            throw new ServiceException(MailErrorCode.MAIL_ATTACHMENT_NAME_INVALID);
        }
        // Windows 保留设备名（取第一个点之前的部分，不区分大小写）
        String base = fileName.split("\\.", 2)[0];
        if (WINDOWS_RESERVED_NAMES.contains(base.toUpperCase())) {
            throw new ServiceException(MailErrorCode.MAIL_ATTACHMENT_NAME_INVALID);
        }
    }
}
