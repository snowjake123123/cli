package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * 客户单据记录产品信息查询入參
 *
 * @author kimi
 * @since 2023-04-11
 **/
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(description = "客户单据记录产品信息查询入參", value = "CrmOrderProductSelVo")
public class CrmOrderProductSelVo extends PageVO {
    private static final long serialVersionUID = -7735668344622409831L;

    @ApiModelProperty("单据id")
    @NotNull(message = "{NotNull.CrmOrderProductSelVo.orderId}")
    private Long orderId;

    @ApiModelProperty("单据类型")
    private Integer orderType;
}
