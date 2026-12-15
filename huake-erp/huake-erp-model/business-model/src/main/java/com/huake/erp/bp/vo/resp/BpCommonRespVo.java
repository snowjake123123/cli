package com.huake.erp.bp.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 业务伙伴所有供货商/服务商/承运商信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-06
 */
@Getter
@Setter
@ToString
@ApiModel("业务伙伴所有供货商,服务商,承运商信息")
public class BpCommonRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -2296481208785011524L;

    @ApiModelProperty("业务伙伴id")
    private Long id;

    @ApiModelProperty("业务伙伴名称")
    private String name;

}
