package com.huake.erp.business.vo.resp.sale;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 销售变更单基础响应信息
 */
@Getter
@Setter
@ApiModel("销售变更单基础响应信息")
public class BizSaleOrderBaseChangeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("变更单主键")
    private Long id;

    @ApiModelProperty("单据编号")
    private String changeCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date changeTime;

    @ApiModelProperty("单据状态（1-未完成，2-执行中，3-已完成）")
    private Integer orderStatus;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("变更理由")
    private String changeReason;

    @ApiModelProperty("制单人")
    private Long preparedBy;

    @ApiModelProperty("变更人名字")
    private String preparedName;

    @ApiModelProperty("操作权限（true-可修改, false-只读）")
    private Boolean operatePermission;

    @ApiModelProperty("是否初始化版本")
    private Boolean isInitVersion;

    @ApiModelProperty("订单类型 12-内销订单 13-出口订单")
    private Integer sourceOrderType;

    /**
     * 变更单关联的正式销售订单主键，销售变更详情提交时回传。
     */
    @ApiModelProperty("来源销售订单主键")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Long sourceOrderId;

    /**
     * 本次销售数量变更处理任务的ID。
     */
    @ApiModelProperty("本次销售数量变更处理任务ID")
    private Long quantitySagaId;

    /**
     * 本次销售数量变更处理任务的状态，取值见SagaInstanceStatusEnum。
     */
    @ApiModelProperty("销售数量变更处理任务状态，取值见SagaInstanceStatusEnum")
    private Integer quantitySagaStatus;

    /**
     * 数量变更任务是否尚未结束；业务数据已更新后，任务仍可能在更新最终执行状态。
     */
    @ApiModelProperty("数量变更任务是否尚未结束；业务数据更新后仍可能在更新任务状态")
    private Boolean quantitySagaActive;

    /**
     * 数量变更任务最近一次失败的错误码。
     */
    @ApiModelProperty("数量变更任务最近一次失败的错误码")
    private String quantitySagaErrorCode;

    /**
     * 数量变更任务最近一次失败的原因。
     */
    @ApiModelProperty("数量变更任务最近一次失败的原因")
    private String quantitySagaErrorMessage;

    /**
     * 本次变更的数量、合同及相关单据是否已全部更新完成。
     */
    @ApiModelProperty("本次变更的数量、合同及相关单据是否已全部更新完成")
    private Boolean quantityBusinessApplied;
}
