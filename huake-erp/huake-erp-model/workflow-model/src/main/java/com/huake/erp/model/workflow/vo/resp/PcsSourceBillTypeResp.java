package com.huake.erp.model.workflow.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 单据返回类型以及字段
 *
 * @author heyangyang
 * @since 2025-01-09
 */
@Getter
@Setter
public class PcsSourceBillTypeResp implements Serializable {

    /**
     * 单据类型
     */
    private Integer billType;

    /**
     * 单据类型名称
     */
    private String billName;
}
