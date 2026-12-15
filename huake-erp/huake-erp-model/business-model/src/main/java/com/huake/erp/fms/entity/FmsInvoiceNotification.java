package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 开票通知单-基础信息表(FmsInvoiceNotification)实体类
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_invoice_notification")
@ApiModel(value = "FmsInvoiceNotification", description = "开票通知单-基础信息表-实体类")
public class FmsInvoiceNotification extends BaseModel {

    @TableId(value = "invoice_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long invoiceId;

    @ApiModelProperty("单据编号")
    private String invoiceCode;

    @ApiModelProperty("单据日期")
    private Date orderDate;

    @ApiModelProperty("单据状态")
    private Integer orderStatus;

    /**
     * ************************
     * 供应商/申请信息
     *****************************/

    @ApiModelProperty("业务伙伴id")
    private Long businessPartnerId;

    @ApiModelProperty("业务伙伴编码")
    private String businessPartnerCode;

    @ApiModelProperty("业务伙伴名称")
    private String businessPartnerName;

    @ApiModelProperty("业务伙伴类型：FmsInvoiceBusinessPartnerEnum：1 供货商，2 承运商，3 收款账户名，4 制单人，5 无")
    private Integer businessPartnerType;

    @ApiModelProperty("申请人")
    private Long applicantId;

    @ApiModelProperty("申请人")
    private String applicantName;

    @ApiModelProperty("申请部门id")
    private Long deptId;

    @ApiModelProperty("申请部门名称")
    private String deptName;

    @ApiModelProperty("申请开票总额（各关联单据申请开票金额之和）")
    private BigDecimal totalInvoiceAmount;

    /**
     * ************************
     * 开票信息
     *****************************/

    @ApiModelProperty("发票类型 FmsInvoiceTypeEnum:  1-数电发票，2-数电纸质发票, 3-增值税电子专用发票, 4-增值税电子普通发票, 5-增值税专用发票, 6-增值税普通发票, 7-其他票据")
    private Integer billType;

    @ApiModelProperty("开票名称")
    private String billingName;


    @ApiModelProperty("纳税人识别号")
    private String taxpayerNo;

    @ApiModelProperty(value = "开户行名称")
    private String depositBankName;

    @ApiModelProperty(value = "开户行账号")
    private String depositBankAccount;

    @ApiModelProperty("开票地址")
    private String billingAddress;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("收票邮箱")
    private String receiveEmail;

    @ApiModelProperty("收票电话")
    private String receivePhone;

    @ApiModelProperty("单据通用备注（通知备注）")
    private String remark;

    @ApiModelProperty(value = "发送状态：0未发送 1已发送")
    private Integer sendStatus;

    @ApiModelProperty("发送日期")
    private Date sendDate;

    @ApiModelProperty("收件人（发送时记录实际收件人姓名）")
    private String consignee;

    @ApiModelProperty("收件邮箱（发送时记录实际收件邮箱）")
    private String consigneeEmail;

    @ApiModelProperty("制单人名称")
    private String createName;

    @ApiModelProperty("单据来源： 生成/新增")
    private String source;

    @ApiModelProperty(value = "异常标识（0 正常 1 异常）")
    private Integer isAbnormal;

    @ApiModelProperty(value = "逆向标记（0 正常 1 作废 2关闭）")
    private Integer isCancel;

    @ApiModelProperty(value = "源单是否发生版本变更 0否 1是")
    private Integer isSourceChanged;

    @ApiModelProperty(value = "源单是否发生撤回 0否 1是")
    private Integer isSourceRevoke;

    @ApiModelProperty("订单冻结状态")
    private Boolean orderFreezeStatus;

    @ApiModelProperty(value = "冻结次数")
    private Integer freezeFrequency;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "乐观锁版本号，新增不传，编辑必须回传")
    @Version
    private Integer version;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableField(exist = false)
    private Integer deleteFlag;

}
