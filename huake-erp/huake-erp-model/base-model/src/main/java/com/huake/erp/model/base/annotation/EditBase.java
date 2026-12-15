package com.huake.erp.model.base.annotation;


import java.io.Serializable;

/**
 * @author kimi
 * @since 2023-02-23
 */
public interface EditBase extends Serializable {

    /**
     * 主键修改记录用，勿删
     *
     * @return int
     */
    Long getMId();
}
