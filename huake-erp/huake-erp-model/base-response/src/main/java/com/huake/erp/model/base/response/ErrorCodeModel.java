package com.huake.erp.model.base.response;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author xiaokang
 * @since 2022-12-06
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
public class ErrorCodeModel implements IResultCode {

    @Serial
    private static final long serialVersionUID = 6393914360133412835L;

    /**
     * code编码
     */
    final int code;
    /**
     * 中文信息描述
     */
    final String message;

}
