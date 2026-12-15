package com.huake.erp.co.vo.req.plan;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 计划分页参数
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoPlanManagePageReqVo", description = "计划管理请求对象")
public class CoPlanManagePageReqVo extends PageVO implements Serializable {

    @ApiModelProperty("计划分类 0：全部 1：我负责的 2我参与的 3我创建的 4抄送我的 5未开始的 " +
            "6进行中的 7已完成的 9已取消的")
    private Integer category;

    @ApiModelProperty(value = "计划类型，0：月度，1：季度，5：年度,无值就是全部")
    private Integer planType;

    @ApiModelProperty("切换页签：0：我的，1：团队")
    private Integer tab;
    /**
     * 计划等级漏斗
     */
    @ApiModelProperty("计划等级漏斗(1:员工计划 2:团队计划 3:公司计划)")
    private List<Integer> planLevels;
    /**
     * 优先级漏斗
     */
    @ApiModelProperty("优先级漏斗")
    private List<Long> priorityLevelIds;

    @ApiModelProperty("状态漏斗，5未开始，6进行中，7已完成，9已取消")
    private List<Integer> states;

    @ApiModelProperty("负责人漏斗")
    private List<Long> mainIds;

    @ApiModelProperty("参与人漏斗")
    private List<Long> joinIds;

    @ApiModelProperty(value = "参与人漏斗是否含空", hidden = true)
    private Boolean joinIdsContainNull;

    @ApiModelProperty("抄送人漏斗")
    private List<Long> remindIds;

    @ApiModelProperty(value = "抄送人漏斗是否含空", hidden = true)
    private Boolean remindIdsContainNull;

    @ApiModelProperty("创建人漏斗")
    private List<Long> createBys;
    /**
     * 计划周期类型漏斗
     */
    @ApiModelProperty("计划周期类型漏斗 0月度计划、1季度计划、5年度计划")
    private List<Integer> cycleTypes;

    @ApiModelProperty("时间类型 0创建时间，1计划开始时间，2计划结束时间，3期望完成时间，4实际开始时间，5实际开始时间")
    private Integer dateType;
    /**
     * 开始时间
     */
    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    /**
     * 结束时间
     */
    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty(value = "当前登录人", hidden = true)
    private Long currentUserId;

    @ApiModelProperty(value = "当前计划id")
    private Long planId;

    @ApiModelProperty(value = "当前计划周期类型，0：月度，1：季度，5：年度", hidden = true)
    private Integer cycleType;
    /**
     * 计划id
     */
    @ApiModelProperty("计划id")
    private List<Long> planIds;

    /**
     * 排除的计划id
     */
    @ApiModelProperty("排除的计划id")
    private List<Long> excludePlanIds;

}
