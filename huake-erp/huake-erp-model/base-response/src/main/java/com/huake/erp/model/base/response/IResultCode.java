package com.huake.erp.model.base.response;

import java.io.Serializable;

/**
 * @author xiaokang
 * @since 2023-04-08
 */
public interface IResultCode extends Serializable {

    /**
     * 消息
     *
     * @return String
     */
    String getMessage();

    /**
     * 状态码
     *
     * @return int
     */
    int getCode();

}

