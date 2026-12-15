package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 单据状态vo
 *
 * @author xiaokang
 * @since 2024-12-04
 */
@Data
@ToString
@ApiModel(value = "BizOrderStatusRespVo", description = "单据状态-详情数据")
public class BizOrderStatusRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4871071706954848325L;

    @ApiModelProperty("单据ID")
    private Long id;

    @ApiModelProperty("单据状态")
    private Integer status;

    @ApiModelProperty("单据编码")
    private String code;
}

