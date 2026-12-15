package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 客户统计
 *
 * @author heyangyang
 * @since 2024-06-27
 */
@Getter
@Setter
@ToString
public class CustomerStatisticRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8443295079354521636L;
    /**
     * 私海成交客户数
     */
    @ApiModelProperty(value = "私海成交客户数")
    private int privateSeaDeal;

    /**
     * 私海未成交客户数
     */
    @ApiModelProperty(value = "私海未成交客户数")
    private int privateSeaUnfilled;

    /**
     * 公海成交客户数
     */
    @ApiModelProperty(value = "公海成交客户数")
    private int openSeaDeal;

    /**
     * 公海未成交客户数
     */
    @ApiModelProperty(value = "公海未成交客户数")
    private int openSeaUnfilled;
}
