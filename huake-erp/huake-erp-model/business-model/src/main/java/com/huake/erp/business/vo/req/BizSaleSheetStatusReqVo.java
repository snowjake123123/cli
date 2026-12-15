package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 单据状态变更实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-01
 */
@Getter
@Setter
@ToString
@ApiModel("单据状态变更实体类")
public class BizSaleSheetStatusReqVo implements Serializable {
    private static final long serialVersionUID = 2766394110343170998L;

    /**
     * 单据id
     */
    @ApiModelProperty("单据id")
    @NotEmpty(message = "{NotEmpty.BizSaleSheetStatusReqVo.ids}")
    private List<Long> ids;

    /**
     * 单据状态
     */
    @ApiModelProperty("单据状态,0：已完成，1：执行中，2：未完成，3：已作废")
    @NotNull(message = "{NotNull.BizSaleSheetStatusReqVo.status}")
    @Max(3)
    @Min(0)
    private Integer status;

}
