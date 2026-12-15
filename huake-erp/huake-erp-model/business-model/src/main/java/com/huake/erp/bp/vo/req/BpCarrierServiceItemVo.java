package com.huake.erp.bp.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 承运商服务项目信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-05
 */
@Getter
@Setter
@ToString
@ApiModel("承运商服务项目信息")
public class BpCarrierServiceItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7346280258509965019L;

    @ApiModelProperty("承运商id")
    @NotNull
    private Long carrierId;

    @ApiModelProperty("服务项目名称")
    @NotBlank
    private String serviceName;

    @ApiModelProperty("备注")
    private String remarks;

}
