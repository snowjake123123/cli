package com.huake.erp.fms.declaration.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 财务退税申报批次明细表。
 * 明细表无 delete_flag 列，采用物理删除；实体不继承 BaseModel（其 deleteFlag 带 @TableLogic），
 * 公共字段直接声明，由 DefaultDbFieldHandler 非 BaseModel 分支兜底填充。
 *
 * @author sunxk
 * @since 2026-09-11
 */
@Getter
@Setter
@TableName("fms_tax_refund_declaration_item")
public class FmsTaxRefundDeclarationItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("申报批次主表ID，不建立物理外键")
    private Long batchId;

    @ApiModelProperty("行号，批次内展示序号，重复导入时随新文件重排")
    private Integer lineNo;

    @ApiModelProperty("出口发票号")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String exportInvoiceNo;

    @ApiModelProperty("退税额，本行预估退税金额")
    private BigDecimal estimatedRefundAmount;

    /**
     * 批次内业务去重键，重复导入按批次+报关单号匹配覆盖。
     */
    @ApiModelProperty("出口货物报关单号")
    private String customsNo;

    /**
     * 出口货物报关单号移除末尾3位商品项号后的报关单号，用于关联电子报关单；系统内不存在时仅记录不做关联。
     */
    @ApiModelProperty("报关单号（去除商品项号）")
    private String sysCustomsNo;

    @ApiModelProperty("代理出口货物证明号")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String agencyExportCertNo;

    @ApiModelProperty("出口日期")
    private Date exportDate;

    @ApiModelProperty("出口商品代码，即HS编码")
    private String hsCode;

    @ApiModelProperty("出口商品名称")
    private String productName;

    @ApiModelProperty("计量单位")
    private String unit;

    @ApiModelProperty("出口数量")
    private BigDecimal exportQuantity;

    @ApiModelProperty("美元离岸价")
    private BigDecimal usdFobAmount;

    @ApiModelProperty("是否暂不办理：0否、1是，暂不办理行不参与退税汇总")
    private Integer suspendFlag;

    @ApiModelProperty("创建人ID")
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    @ApiModelProperty("最后修改人ID")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty("最后修改时间")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
}
