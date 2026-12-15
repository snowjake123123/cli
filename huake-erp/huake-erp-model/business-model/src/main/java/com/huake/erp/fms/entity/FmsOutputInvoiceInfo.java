package com.huake.erp.fms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 销项发票 发票信息(FmsOutputInvoiceInfo)实体类
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_output_invoice_info")
@ApiModel(value = "FmsOutputInvoiceInfo", description = "销项发票 发票信息-实体类")
public class FmsOutputInvoiceInfo {
    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 销项发票id
     */
    @ApiModelProperty("销项/进项发票id")
    @NotNull(message = "{NotNull.FmsOutputInvoiceInfo.invoiceId}")
    private Long invoiceId;
    /**
     * 关联发票类型 0 进项, 1销项
     */
    @ApiModelProperty("关联发票类型 50 进项, 49销项")
    private Integer invoiceSource;

    @ApiModelProperty("发票来源 0 增值税发票管理系统 1 电子发票服务平台")
    private Integer billType;
    /**
     * 发票代码
     */
    @ApiModelProperty("发票代码")
    private String invoiceName;
    /**
     * 发票号码
     */
    @ApiModelProperty("发票号码")
    private String invoiceNum;
    /**
     * 开票日期
     */
    @ApiModelProperty("开票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date invoiceDate;

    @ApiModelProperty("合计金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal invoiceAmount;

    @ApiModelProperty(name = "是否含税", notes = "0否 1 是")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Boolean isTax;

    @ApiModelProperty(value = "含税金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal totalAmount;
    /**
     * 发票校验码
     */
    @ApiModelProperty("发票校验码")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String invoiceCheckCode;

    @ApiModelProperty("关联订单id")
    private Long sourceOrderId;

    @ApiModelProperty("关联订单编码")
    private String sourceOrderCode;

    @ApiModelProperty("核销金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal writtenOffAmount;

    @ApiModelProperty("未核销金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal unwrittenOffAmount;

    /**
     * 发票原件id ps: 此处关联sys_file_related的related_id
     */
    @ApiModelProperty("发票原件id")
    private Long invoiceFileId;

    /**
     * 发票原件名称
     */
    @ApiModelProperty("发票原件名称")
    @TableField(exist = false)
    private String invoiceFileName;

    /**
     * 发票原件地址
     */
    @ApiModelProperty("发票原件地址")
    @TableField(exist = false)
    private String invoiceFilePath;

    @ApiModelProperty("是否可修改")
    private Boolean allowModify;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

    /**
     * 文件信息
     */
    @ApiModelProperty("文件信息")
    @TableField(exist = false)
    private BizFileReq fileReq;

    /**
     * 文件详情信息
     */
    @ApiModelProperty("文件详情信息")
    @TableField(exist = false)
    private List<BizFileResp> fileResp;

    /**
     * 购买方名称
     */
    @ApiModelProperty("购买方名称")
    private String buyerName;

    /**
     * 销售方名称
     */
    @ApiModelProperty("销售方名称")
    private String sellerName;

    @ApiModelProperty("组织id")
    private Long orgId;
}
