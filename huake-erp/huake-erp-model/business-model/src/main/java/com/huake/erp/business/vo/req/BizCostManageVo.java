package com.huake.erp.business.vo.req;

import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizCost;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-03-08
 */
@Getter
@Setter
@ToString
@ApiModel("单据费用信息维护 VO")
public class BizCostManageVo implements Serializable {

    private static final long serialVersionUID = -125859683329115953L;

    @ApiModelProperty(value = "单据id")
    @NotNull(message = "{NotNull.BizCostManageVo.billId}")
    private Long billId;

    @ApiModelProperty(value = "单据类型 参考 BizSourceBillTypeEnum")
    @NotNull(message = "{NotNull.BizCostManageVo.billType}")
    private Integer billType;

    @ApiModelProperty(value = "新增的费用信息 没有新增的传空数组")
    private List<@Valid BizCost> addCosts = Lists.newArrayList();

    @ApiModelProperty(value = "修改的费用信息 没有修改的传空数组")
    private List<@Valid BizCost> editCosts = Lists.newArrayList();

    @ApiModelProperty(value = "删除的费用id 没有删除的传空数组")
    private List<Long> deleteCostIds = Lists.newArrayList();

}
