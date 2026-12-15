package com.huake.erp.model.workflow.vo.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.model.base.response.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 业务事件返回值(拦截器/触发器)
 *
 * @author wangkai
 * @since 2023-03-14
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class PcsBizEventResult implements Serializable {

    @Serial
    private static final long serialVersionUID = -65120423811892761L;

    /**
     * 事件结果 true-通过 false-不通过
     */
    private boolean result;

    /**
     * 提示信息
     */
    private String message;
    /**
     * 错误码
     */
    private int code;
    @JsonIgnore
    private Object[] args;

    /**
     * 成功方法
     *
     * @return 业务事件返回值(拦截器 / 触发器)
     */
    public static PcsBizEventResult success() {
        return create(true, "", ResultCode.SUCCESS.getCode(), null);
    }

//    /**
//     * 失败方法
//     *
//     * @param message 提示信息
//     * @return 业务事件返回值(拦截器 / 触发器)
//     */
//    public static PcsBizEventResult fail(String message) {
//        return create(false, message, ResultCode.INTERNAL_SERVER_ERROR.getCode());
//    }

    public static PcsBizEventResult fail(IResultCode code) {
        return create(false, code.getMessage(), code.getCode(), null);
    }

    public static PcsBizEventResult fail(IResultCode code, Object... args) {
        return create(false, code.getMessage(), code.getCode(), args);
    }

    /**
     * 创建方法
     *
     * @param result  事件结果 true-通过 false-不通过
     * @param message 提示信息
     * @param code
     * @param args
     * @return 业务事件返回值(拦截器 / 触发器)
     */
    private static PcsBizEventResult create(boolean result, String message, int code, Object[] args) {
        return new PcsBizEventResult(result, message, code, args);
    }

    public ErrorCodeModel errorCode() {
        return new ErrorCodeModel(code, message);
    }
}
