package com.huake.erp.crm.vo.resp.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * app 客户归并返回数据
 *
 * @author heyangyang
 * @since 2024-01-23
 */
@Getter
@Setter
@ApiModel(value = "CustomerIncorporatePageRespVo", description = "客户归并返回数据")
public class CustomerIncorporatePageRespVo implements Serializable {

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long id;

    /**
     * 名称
     */
    @ApiModelProperty("名称")
    private String name;

    /**
     * 客户编码
     */
    @ApiModelProperty("客户编码")
    private String code;

    /**
     * 邮箱
     */
    @ApiModelProperty("邮箱")
    private String mail;


}
