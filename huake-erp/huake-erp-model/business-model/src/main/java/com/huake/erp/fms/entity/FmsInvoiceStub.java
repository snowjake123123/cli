package com.huake.erp.fms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 发票存根主表(FmsInvoiceStub)实体类
 *
 * @author kimi
 * @since 2026-06-11
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_invoice_stub")
@ApiModel(value = "FmsInvoiceStub", description = "发票存根主表-实体类")
public class FmsInvoiceStub extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 发票存根ID
     */
    @TableId(value = "invoice_stub_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("发票存根ID")
    private Long invoiceStubId;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 发票来源：1电子发票服务平台 2增值税发票管理系统 3其他
     */
    @ApiModelProperty("发票类型：1电子发票服务平台 2增值税发票管理系统 3其他")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer invoiceSource;

    /**
     * 发票原件MD5，仅用于去重和展示，文件关系由统一文件关系表维护
     */
    @ApiModelProperty("发票原件MD5，仅用于去重和展示，文件关系由统一文件关系表维护")
    private String invoiceFileMd5;

    /**
     * 发票原件文件名快照
     */
    @ApiModelProperty("发票原件文件名快照")
    private String invoiceFileName;

    /**
     * 发票原件后缀快照：pdf/ofd/xml
     */
    @ApiModelProperty("发票原件后缀快照：pdf/ofd/xml")
    private String invoiceFileSuffix;

    /**
     * 开票人
     */
    @ApiModelProperty("开票人")
    @Size(max = 10, message = "{Size.FmsInvoiceStub.drawerName}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String drawerName;

    /**
     * 开票日期
     */
    @ApiModelProperty("开票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;
    /**
     * 发票代码
     */
    @ApiModelProperty("发票代码")
    @Size(max = 30, message = "{Size.FmsInvoiceStub.invoiceCode}")
    private String invoiceCode;
    /**
     * 发票号码
     */
    @ApiModelProperty("发票号码")
    @Size(max = 30, message = "{Size.FmsInvoiceStub.invoiceNum}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String invoiceNum;

    /**
     * 发票流向：1进项发票 2销项发票 3其他票据
     */
    @ApiModelProperty("发票流向：1进项发票 2销项发票 3其他票据")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer invoiceType;

    /**
     * 存根来源业务类型：1手工 2导入 3差旅报销单 4进项发票 5销项发票
     */
    @ApiModelProperty("存根来源业务类型：1手工 2导入 3差旅报销单 4进项发票 5销项发票")
    private Integer sourceBizType;

    /**
     * 来源业务单据ID
     */
    @ApiModelProperty("来源业务单据ID")
    private Long sourceBillId;

    /**
     * 来源业务单据编号
     */
    @ApiModelProperty("来源业务单据编号")
    private String sourceBillCode;

    /**
     * 购买方名称
     */
    @ApiModelProperty("购买方名称")
    @Size(max = 100, message = "{Size.FmsInvoiceStub.buyerName}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String buyerName;

    /**
     * 销售方名称
     */
    @ApiModelProperty("销售方名称")
    @Size(max = 100, message = "{Size.FmsInvoiceStub.sellerName}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String sellerName;

    /**
     * 发票票种：1.数电发票 2.数电纸质发票 3.增值税电子专用发票 4.增值税电子普通发票 5.增值税专用发票 6.增值税普通发票，7.其他票据
     */
    @ApiModelProperty("发票票种：1.数电发票 2.数电纸质发票 3.增值税电子专用发票 4.增值税电子普通发票 5.增值税专用发票 6.增值税普通发票，7.其他票据")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer invoiceKind;

    /**
     * 核销状态：0未核销 1部分核销 2已核销
     */
    @ApiModelProperty("核销状态：0未核销 1部分核销 2已核销")
    private Integer writeOffStatus;

    /**
     * 已核销金额
     */
    @ApiModelProperty("已核销金额")
    private BigDecimal writtenOffAmount;

    /**
     * 未核销金额
     */
    @ApiModelProperty("未核销金额")
    private BigDecimal unwrittenOffAmount;

    /**
     * 金额不含税合计
     */
    @ApiModelProperty("金额不含税合计")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @BigDecimalCustomize(scale = 12)
    private BigDecimal amountWithoutTax;

    /**
     * 税额合计
     */
    @ApiModelProperty("税额合计")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @BigDecimalCustomize(scale = 12)
    private BigDecimal taxAmount;

    /**
     * 价税合计
     */
    @ApiModelProperty("价税合计")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @BigDecimalCustomize(scale = 12)
    private BigDecimal totalAmount;

    /**
     * 是否正数发票：1是 0否
     */
    @ApiModelProperty("是否正数发票：1是 0否")
    @NotNull(message = "NotNull.FmsInvoiceStub.positiveFlag")
    private Boolean positiveFlag;

    @ApiModelProperty("关联正数发票id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long relatedPositiveInvoiceId;

    /**
     * 关联正数发票号码
     */
    @ApiModelProperty("关联正数发票号码")
    @Size(max = 30, message = "{Size.FmsInvoiceStub.relatedPositiveInvoiceNum}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String relatedPositiveInvoiceNum;

    /**
     * 红冲状态预留：0未红冲
     */
    @ApiModelProperty("红冲状态预留：0未红冲, 1 部分红冲, 2 全部红冲")
    private Integer redReverseStatus;

    /**
     * 已红冲金额预留
     */
    @ApiModelProperty("已红冲金额预留")
    private BigDecimal redReversedAmount;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    @Size(max = 100, message = "{Size.FmsInvoiceStub.remark}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;

    /**
     * 乐观锁版本号
     */
    @ApiModelProperty("乐观锁版本号")
    @Version
    private Integer version;

    @ApiModelProperty("发票内容税额总计")
    @TableField(exist = false)
    @BigDecimalCustomize(scale = 12)
    private BigDecimal invoiceContentTaxAmountTotal;

    @ApiModelProperty("发票内容不含税金额总计")
    @TableField(exist = false)
    @BigDecimalCustomize(scale = 12)
    private BigDecimal invoiceContentAmountWithoutTaxTotal;

    @ApiModelProperty("发票内容金额总计")
    @TableField(exist = false)
    @BigDecimalCustomize(scale = 12)
    private BigDecimal invoiceContentAmountTotal;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableField(exist = false)
    private Integer deleteFlag;
}
