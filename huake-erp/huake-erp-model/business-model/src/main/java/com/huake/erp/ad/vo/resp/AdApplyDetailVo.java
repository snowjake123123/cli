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
import java.util.List;

/**
 * 广告申请详情响应VO
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString
@ApiModel("广告申请详情响应")
public class AdApplyDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /* ========== 基本信息 ========== */

    @ApiModelProperty("申请ID")
    private Long applyId;

    @ApiModelProperty("申请编号")
    private String applyNo;

    @ApiModelProperty("计划名称")
    private String planName;

    @ApiModelProperty("渠道ID")
    private Long channelId;

    @ApiModelProperty("渠道名称")
    private String channelName;

    @ApiModelProperty("品牌或产品名称")
    private String brandProduct;

    @ApiModelProperty("店铺或账号ID（存 marketing_ad_channel_shop.shop_id）")
    private String shopAccountId;

    @ApiModelProperty("店铺名称（关联 marketing_ad_channel_shop 冗余返回）")
    private String shopName;

    @ApiModelProperty("服务商/联系人")
    private String serviceProvider;

    @ApiModelProperty("申请人ID")
    private Long applicantId;

    @ApiModelProperty("申请人姓名")
    private String applicantName;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("申请日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date applyDate;

    @ApiModelProperty("截止日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deadlineDate;

    @ApiModelProperty("计划开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planStartDate;

    @ApiModelProperty("计划结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planEndDate;

    @ApiModelProperty("推广说明")
    private String description;

    /* ========== 费用信息 ========== */

    @ApiModelProperty("费用总计（原币）")
    private BigDecimal totalBudget;

    @ApiModelProperty("费用总计（本位币）")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("币种")
    private String currency;

    @ApiModelProperty("汇率")
    private BigDecimal exchangeRate;

    /* ========== 状态与备注 ========== */

    @ApiModelProperty("状态")
    private Integer status;

    @ApiModelProperty("状态描述")
    private String statusDesc;

    @ApiModelProperty("审批流程模型ID")
    private Long instanceId;

    @ApiModelProperty("流程状态：4-未提交，0-审批中，1-审核通过，2-审批驳回")
    private Integer flowStatus;

    @ApiModelProperty("流程状态描述")
    private String flowStatusDesc;

    @ApiModelProperty("驳回原因")
    private String rejectReason;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("已付款金额")
    private BigDecimal paidAmount;

    @ApiModelProperty("付款申请单号")
    private String paymentNo;

    /* ========== 素材管理 ========== */

    @ApiModelProperty("素材列表")
    private List<MaterialItem> materials;

    /**
     * 素材项内部类
     */
    @Getter
    @Setter
    @ToString
    public static class MaterialItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("素材ID")
        private Long materialId;

        @ApiModelProperty("素材类型")
        private String materialType;

        @ApiModelProperty("素材名称")
        private String materialName;

        @ApiModelProperty("素材URL")
        private String materialUrl;

        @ApiModelProperty("尺寸规格")
        private String materialSize;

        @ApiModelProperty("缩略图URL")
        private String thumbnailUrl;

        @ApiModelProperty("排序号")
        private Integer sortOrder;

        @ApiModelProperty("费用类型：cpc-点击，cpm-千次展示，cpa-行动，fixed-固定")
        private String costType;

        @ApiModelProperty("费用金额（原币）")
        private BigDecimal costAmount;

        @ApiModelProperty("计划开始日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date planStartDate;

        @ApiModelProperty("计划结束日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date planEndDate;

        @ApiModelProperty("投放终端：pc-电脑端，mobile-移动端，pc_mobile-电脑+移动")
        private String terminal;

        @ApiModelProperty("备注")
        private String remark;
    }
}
