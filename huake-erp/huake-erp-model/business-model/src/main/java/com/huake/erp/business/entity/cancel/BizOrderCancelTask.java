package com.huake.erp.business.entity.cancel;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.enums.BizCancelApprovalResultEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 订单作废任务表(BizOrderCancelTask)实体类
 *
 * @author xiaokang
 * @since 2024-11-11 13:34:08
 */
@Setter
@Getter
@ToString
@TableName(value = "biz_order_cancel_task")
@ApiModel(value = "BizOrderCancelTask", description = "订单作废任务表-实体类")
public class BizOrderCancelTask implements Serializable {

    @Serial
    private static final long serialVersionUID = -30320174631145275L;

    /**
     * 主键ID
     */
    @ApiModelProperty("主键ID")
    @TableId
    private Long taskId;
    /**
     * 作废流程ID
     */
    @ApiModelProperty("作废流程ID")
    private Long flowId;
    /**
     * 制单人ID
     */
    @ApiModelProperty("制单人ID")
    private Long createBy;
    /**
     * 制单人名称
     */
    @ApiModelProperty("制单人名称")
    private String createName;
    /**
     * 是否生效
     */
    @ApiModelProperty("是否生效")
    private Boolean isEnable;
    /**
     * 是否上级
     */
    @ApiModelProperty("是否上级 默认否")
    private Boolean isSuperiors;
    /**
     * 处理结果： 0-未处理 1-同意 2-拒绝
     *
     * @see BizCancelApprovalResultEnum
     */
    @ApiModelProperty("处理结果： 0-未处理 1-同意 2-拒绝")
    private Integer approvalResult;
    /**
     * 处理人ID
     */
    @ApiModelProperty("处理人ID")
    private Long approvalBy;
    /**
     * 处理人名称
     */
    @ApiModelProperty("处理人名称")
    private String approvalName;
    /**
     * 处理意见
     */
    @ApiModelProperty("处理意见")
    private String approvalReason;
    /**
     * 处理时间
     */
    @ApiModelProperty("处理时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date approvalTime;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

}


