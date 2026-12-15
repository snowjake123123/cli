package com.huake.erp.fms.customs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 电子报关单与退税申报批次的单据级关联表。
 * <p>由退税申报单导入按"报关单"整体重建（物理删除 + 批量插入），保存该报关单被申报过的全部批次。
 * 主表 {@code fms_tax_refund_customs_declaration} 的 {@code tax_refund_batch_no} 仅保存主批次单值快照，
 * 完整批次以本表为准。</p>
 *
 * @author sunxk
 * @since 2026-09-16
 */
@Getter
@Setter
@TableName("fms_tax_refund_customs_declaration_batch")
public class FmsTaxRefundCustomsDeclarationBatchRel extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("退税电子报关单主表ID，不建立物理外键")
    private Long customsDeclarationId;

    @ApiModelProperty("退税申报批次主表ID，不建立物理外键")
    private Long batchId;

    @ApiModelProperty("申报批次号快照：申报年月yyyyMM + 3位批次序号，如202608001")
    private String batchNo;

    @ApiModelProperty("申报年月快照，格式yyyy-MM")
    private String taxPeriod;
}
