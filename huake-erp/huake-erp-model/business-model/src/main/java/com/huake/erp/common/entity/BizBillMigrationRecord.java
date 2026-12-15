package com.huake.erp.common.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 跟进记录迁移单(BizBillMigrationRecord)实体类
 * 用于记录迁移审批流的提交参数，等待审批通过后执行实际的数据迁移操作。
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "biz_bill_migration_record")
@ApiModel(value = "BizBillMigrationRecord", description = "跟进记录迁移单")
public class BizBillMigrationRecord extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("迁移单ID")
    @TableId
    private Long migrationId;

    @ApiModelProperty("迁移单编号")
    private String migrationCode;

    @ApiModelProperty("档案类型，对应 BizSourceBillTypeEnum (58:客户，59:供货商，60:承运商，61:服务商)")
    private Integer archiveType;

    @ApiModelProperty("记录类型 (1: 沟通记录, 2: 联系记录, 3: 指导建议)")
    private Integer recordType;

    @ApiModelProperty("原对象ID (如客户/供货商ID)")
    private Long sourceObjId;

    @ApiModelProperty("原联系人ID")
    private Long sourceContactId;

    @ApiModelProperty("目标对象ID (如客户/供货商ID)")
    private Long targetObjId;

    @ApiModelProperty("目标联系人ID")
    private Long targetContactId;

    @ApiModelProperty("迁移范围开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("迁移范围结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("审批流程模型ID")
    private Long instanceId;

    @ApiModelProperty("审批状态，对应 PcsFlowStateEnum")
    private Integer flowStatus;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("创建人名称")
    private String createName;
}
