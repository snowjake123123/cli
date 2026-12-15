package com.huake.erp.ad.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 广告台账列表响应VO（PRD 4.2.2 执行明细表字段）
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString
@ApiModel("广告台账列表响应")
public class AdLedgerPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("台账ID（素材明细ID）")
    private Long ledgerId;

    @ApiModelProperty("素材ID（更新实际日期/备注时使用）")
    private Long materialId;

    @ApiModelProperty("关联申请ID")
    private Long applyId;

    @ApiModelProperty("关联申请单号")
    private String applyNo;

    @ApiModelProperty("渠道ID")
    private Long channelId;

    @ApiModelProperty("渠道名称（按渠道视图显示，按品牌视图亦显示）")
    private String channelCategory;

    @ApiModelProperty("品牌名称")
    private String brandProduct;

    @ApiModelProperty("店铺名称")
    private String shopName;

    @ApiModelProperty("资源类型（广告资源类型）")
    private String resourceType;

    @ApiModelProperty("推广产品/关键词")
    private String productKeyword;

    @ApiModelProperty("申请人ID")
    private Long applicantId;

    @ApiModelProperty("申请人姓名")
    private String applicantName;

    @ApiModelProperty("申请日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date applyDate;

    @ApiModelProperty("费用类型")
    private String costType;

    @ApiModelProperty("费用金额")
    private BigDecimal costAmount;

    @ApiModelProperty("币种")
    private String currency;

    @ApiModelProperty("计划开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planStartDate;

    @ApiModelProperty("计划结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planEndDate;

    @ApiModelProperty("计划执行月数（自动计算，ceil(天数/30)，最小1）")
    private Integer planExecMonths;

    @ApiModelProperty("实际开始日期（可编辑，填写后状态变为执行中）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualStartDate;

    @ApiModelProperty("实际结束日期（可编辑，填写后状态变为已完成）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualEndDate;

    @ApiModelProperty("实际执行月数（有实际结束日期时自动计算，无则null）")
    private Integer actualExecMonths;

    @ApiModelProperty("计划月均摊（费用金额÷计划执行月数，免费赠送为0）")
    private BigDecimal planMonthlyAmort;

    @ApiModelProperty("实际月均摊（执行中=计划月均摊，已完成=费用金额÷实际执行月数）")
    private BigDecimal actualMonthlyAmort;

    @ApiModelProperty("资源状态：0-未开始，1-执行中，2-已完成")
    private Integer resourceStatus;

    @ApiModelProperty("资源状态描述")
    private String resourceStatusDesc;

    @ApiModelProperty("备注（可编辑）")
    private String remark;
}
