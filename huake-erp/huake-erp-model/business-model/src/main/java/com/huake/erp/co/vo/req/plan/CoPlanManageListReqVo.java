package com.huake.erp.co.vo.req.plan;

import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 计划list查询请求对象
 *
 * @author lwk
 * @date 2025/06/24
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoPlanManageListReqVo", description = "计划list查询请求对象")
public class CoPlanManageListReqVo extends KeywordVo {

    @ApiModelProperty("计划id")
    private Long planId;
    /**
     * 优先级漏斗
     */
    @ApiModelProperty("优先级漏斗")
    private List<Long> priorityLevelIds;

    @ApiModelProperty("状态漏斗，5未开始，6进行中，7已完成，9已取消")
    private List<Integer> states;

    @ApiModelProperty("负责人漏斗")
    private List<Long> mainIds;
}
