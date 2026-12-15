package com.huake.erp.fms.vo.resp;


import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 开票通知单分页列表
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsInvoiceNotificationPageVo", description = "开票通知单分页列表")
@NoArgsConstructor
public class FmsInvoiceNotificationPageVo implements Serializable {
    private static final long serialVersionUID = -20484939104278656L;

    @ApiModelProperty("主键")
    private Long invoiceId;

    @ApiModelProperty("单据编号")
    private String invoiceCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty(value = "制单人")
    private Long createBy;

    @ApiModelProperty("制单人名称")
    private String createName;

    @ApiModelProperty("业务伙伴名称")
    private Long businessPartnerId;

    @ApiModelProperty("业务伙伴名称")
    private String businessPartnerName;

    @ApiModelProperty("开票总额")
    private BigDecimal totalInvoiceAmount;

    @ApiModelProperty("源单类型")
    private Integer sourceType = 3;

    @ApiModelProperty("源单编号")
    private List<FmsInvoiceNotificationSourceOrderPageVo> sourceOrderList;

    @ApiModelProperty("收件人")
    private String consignee;

    @ApiModelProperty("邮箱")
    private String email;

    @ApiModelProperty("发送状态： 0 未发送， 1 已发送")
    private Integer sendStatus;

    @ApiModelProperty("发送日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sendDate;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

}
