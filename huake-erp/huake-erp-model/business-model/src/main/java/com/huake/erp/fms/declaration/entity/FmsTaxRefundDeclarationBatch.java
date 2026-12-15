package com.huake.erp.fms.declaration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 财务退税申报批次主表。
 *
 * @author sunxk
 * @since 2026-09-11
 */
@Getter
@Setter
@TableName("fms_tax_refund_declaration_batch")
public class FmsTaxRefundDeclarationBatch extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 申报批次号，规则：申报年月yyyyMM+申报批次序号，如202608001，租户+组织范围内业务唯一。
     */
    @ApiModelProperty("申报批次号")
    private String batchNo;

    @ApiModelProperty("申报年月，格式yyyy-MM，如2026-08")
    private String taxPeriod;

    @ApiModelProperty("申报批次序号，同一申报年月内递增，如001")
    private String batchSeq;

    @ApiModelProperty("申报人")
    private String declarationName;

    @ApiModelProperty("申报日期")
    private Date declarationDate;

    @ApiModelProperty("批次核算币种")
    private String currency;

    @ApiModelProperty("预估退税总额，批次下有效明细退税额汇总")
    private BigDecimal estimatedRefundAmount;

    @ApiModelProperty("实际到账总额，来自到账明细核销汇总")
    private BigDecimal actualReceivedAmount;

    @ApiModelProperty("到账状态：0未到账、1部分到账、2全部到账")
    private Integer arrivalStatus;

    @ApiModelProperty("来源文件ID")
    private Long sourceFileId;

    @ApiModelProperty("来源文件名")
    private String sourceFileName;

    @ApiModelProperty("来源文件哈希值")
    private String sourceFileHash;

    @ApiModelProperty("导入任务批次号")
    private String importBatchNo;

    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
