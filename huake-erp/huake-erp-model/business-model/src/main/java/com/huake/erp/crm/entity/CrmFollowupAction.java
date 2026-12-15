package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 影响待跟进原因及其回算的成功业务动作。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("crm_followup_action")
@ApiModel(value = "CrmFollowupAction", description = "客户待跟进有效业务动作")
public class CrmFollowupAction extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 技术主键。
     */
    @ApiModelProperty("技术主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 租户、组织范围内稳定且幂等的业务身份。
     */
    @ApiModelProperty("稳定业务身份")
    private String code;

    /**
     * 客户 ID。
     */
    @ApiModelProperty("客户 ID")
    private Long customerId;

    /**
     * 动作影响的业务归属人员 ID。
     */
    @ApiModelProperty("业务归属人员 ID")
    private Long userId;

    /**
     * 动作影响的分管关系 ID。
     */
    @ApiModelProperty("分管关系 ID")
    private Long chargeUserId;

    /**
     * 动作发生时的分管关系代次。
     */
    @ApiModelProperty("分管关系代次")
    private Long assignmentVersion;

    /**
     * 动作类型：1联系记录、2聚合沟通、3邮件发送、4邮件标已处理、5订单提交。
     */
    @ApiModelProperty("动作类型")
    private Integer actionType;

    /**
     * 动作来源类型：联系动作1为客户联系、4为线索联系；沟通2、邮件3，订单沿用单据类型。
     */
    @ApiModelProperty("来源类型")
    private Integer sourceType;

    /**
     * 来源主键。
     */
    @ApiModelProperty("来源主键")
    private Long sourceId;

    /**
     * 来源提交或修改代次。
     */
    @ApiModelProperty("来源版本")
    private Long sourceVersion;

    /**
     * 业务成功的原始时点。
     */
    @ApiModelProperty("业务生效时间")
    private Date effectiveAt;

    /**
     * 动作有效状态：0失效、1有效。
     */
    @ApiModelProperty("动作有效状态")
    private Integer validStatus;

    /**
     * 失效时点。
     */
    @ApiModelProperty("动作失效时间")
    private Date invalidatedAt;

    /**
     * 跨服务事件身份。
     */
    @ApiModelProperty("来源事件 ID")
    private String eventId;

    /**
     * 实际操作人员 ID。
     */
    @ApiModelProperty("实际操作人员 ID")
    private Long operatorId;

    /**
     * 所属组织 ID。
     */
    @ApiModelProperty("所属组织 ID")
    private Long orgId;
}
