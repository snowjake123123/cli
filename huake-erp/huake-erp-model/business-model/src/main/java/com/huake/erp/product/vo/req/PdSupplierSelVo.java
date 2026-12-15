package com.huake.erp.product.vo.req;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 根据条件查询产品信息
 *
 * @author heyangyang
 * @since 2023-11-10
 */
@Getter
@Setter
public class PdSupplierSelVo implements Serializable {

    /**
     * 产品中文名称必填
     */
    private String pdCnName;

    /**
     * 产品中文型号
     */
    private String pdCnModel;

    /**
     * 产品中文规格
     */
    private String specsCnName;
    /**
     * 产品英文规格
     */
    private String specsEnName;

}
