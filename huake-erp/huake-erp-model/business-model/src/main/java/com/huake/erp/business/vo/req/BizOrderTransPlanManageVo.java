package com.huake.erp.business.vo.req;

import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizOrderTransPlan;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 运输方案
 *
 * @author heyangyang
 * @since 2023-05-24
 */
@Getter
@Setter
@ToString
@ApiModel("运输方案实体类")
public class BizOrderTransPlanManageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8365782832910077100L;

    @ApiModelProperty(value = "单据id")
    private Long billId;

    @ApiModelProperty(value = "单据类型 参考 BizSourceBillTypeEnum")
    private Integer billType;

    @ApiModelProperty(value = "新增的运输方案 没有新增的传空数组")
    private List<@Valid BizOrderTransPlan> addTransPlans = Lists.newArrayList();

    @ApiModelProperty(value = "修改的运输方案 没有修改的传空数组")
    private List<@Valid BizOrderTransPlan> editTransPlans = Lists.newArrayList();

    @ApiModelProperty(value = "删除的运输方案id 没有删除的传空数组")
    private List<Long> deleteTransPlanIds = Lists.newArrayList();

}
