package com.huake.erp.common.tools.exception;

import com.huake.erp.model.base.msg.FileErrorCode;
import lombok.Getter;

import java.io.Serial;
import java.util.Arrays;

/**
 * 文件上传异常类
 *
 * @author xiaokang
 * @since 2023-01-12
 */
@Getter
public class InvalidExtensionException extends ServiceException {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String[] allowedExtension;
    private final String extension;
    private final String filename;

    /**
     * 校验异常
     */
    public InvalidExtensionException(String[] allowedExtension, String extension, String filename) {
        super(FileErrorCode.FILE_UPLOAD_ERROR, filename, extension, Arrays.toString(allowedExtension));
        this.allowedExtension = allowedExtension;
        this.extension = extension;
        this.filename = filename;
    }

}
