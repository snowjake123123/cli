package com.huake.erp.fms.customs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 电子报关单状态审计日志。
 *
 * @author sunxk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName("fms_tax_refund_customs_status_log")
public class FmsTaxRefundCustomsStatusLog extends BaseModel {
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("业务主键ID")
    private Long bizId;

    @ApiModelProperty("业务编号")
    private String bizNo;

    @ApiModelProperty("操作类型：IMPORT、SKIP、MATCH、REMATCH、ALLOCATION_SAVE、IMPORT_BATCH_DELETE")
    private String actionType;

    @ApiModelProperty("操作前匹配状态")
    private Integer beforeStatus;

    @ApiModelProperty("操作后匹配状态")
    private Integer afterStatus;

    @ApiModelProperty("异步导入任务ID")
    private Long importTaskId;

    @ApiModelProperty("请求幂等号")
    private String requestNo;

    @ApiModelProperty("审计说明或机器码")
    private String detailMessage;
}
