package com.huake.erp.common.tools.exception;

import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.model.base.response.ResultCode;
import lombok.Getter;

import java.io.Serial;


/**
 * 业务异常
 *
 * @author xiaokang
 * @since 2022-11-01
 */
@Getter
public class ServiceException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 2359767895161832954L;

    private final IResultCode resultCode;
    private final Object[] args;

//    public ServiceException(String message) {
//        super(message);
//        this.args = null;
//        this.resultCode = ResultCode.INTERNAL_SERVER_ERROR;
//    }

    public ServiceException(Exception e) {
        super(e.getMessage(), e);
        this.args = null;
        this.resultCode = ResultCode.INTERNAL_SERVER_ERROR;
    }

    public ServiceException(IResultCode resultCode) {
        super(resultCode.getMessage());
        this.args = null;
        this.resultCode = resultCode;
    }

    public ServiceException(IResultCode resultCode, Throwable cause) {
        super(cause);
        this.args = null;
        this.resultCode = resultCode;
    }

    public ServiceException(IResultCode resultCode, Object... args) {
        super(resultCode.getMessage());
        this.args = args;
        this.resultCode = resultCode;
    }

    /**
     * 提高性能
     *
     * @return Throwable
     */
    @Override
    public Throwable fillInStackTrace() {
        return super.fillInStackTrace();
    }


}