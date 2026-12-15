package com.huake.erp.ad.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 广告申请保存/更新请求VO
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString
@ApiModel("广告申请保存/更新参数")
public class AdApplySaveReqVo {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("申请ID（更新时必传）")
    private Long applyId;

    /**
     * 申请编号：可空；留空时由系统编码规则自动生成（AD-YYYY-NNNN）；
     * 用户手动填写时校验租户+组织维度唯一性，最长 32 字符。
     */
    @ApiModelProperty("申请编号（可空，留空自动生成）")
    private String applyNo;

    @NotBlank(message = "计划名称不能为空")
    @ApiModelProperty("计划名称")
    private String planName;

    /**
     * 投放渠道ID：仅当渠道来源于 marketing_ad_channel 预置渠道表时才有值。
     * 页面投放渠道取自「客户来源」辅助资料（sourceName 字符串），此时该字段为空，以 channelName 为准。
     */
    @ApiModelProperty("投放渠道ID（可空，取自 marketing_ad_channel）")
    private Long channelId;

    @NotBlank(message = "投放渠道不能为空")
    @ApiModelProperty("投放渠道名称（客户来源辅助资料的来源渠道 sourceName）")
    private String channelName;

    @ApiModelProperty("品牌或产品名称")
    private String brandProduct;

    @ApiModelProperty("店铺或账号ID")
    private String shopAccountId;

    @ApiModelProperty("服务商/联系人")
    private String serviceProvider;

    @NotNull(message = "申请部门不能为空")
    @ApiModelProperty("申请部门ID")
    private Long deptId;

    @ApiModelProperty("申请部门名称（冗余存储）")
    private String deptName;

    @NotNull(message = "申请日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("申请日期")
    private Date applyDate;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("截止日期（提醒日）")
    private Date deadlineDate;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("计划开始日期")
    private Date planStartDate;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("计划结束日期")
    private Date planEndDate;

    @ApiModelProperty("输入范围提示/推广说明")
    private String description;

    @ApiModelProperty("费用总计（原币）")
    private BigDecimal totalBudget;

    @ApiModelProperty("申请付款总额（本位币，关联付款申请单金额；为空时默认等于费用总计）")
    private BigDecimal paidAmount;

    @ApiModelProperty("币种")
    private String currency;

    @ApiModelProperty("备注")
    private String remark;

    /** 是否提交审批（false=保存草稿，true=提交申请） */
    @ApiModelProperty("是否提交审批")
    private Boolean submitForApproval = false;

    /** 审批流程模型ID（提交审批时由前端流程选择组件回传） */
    @ApiModelProperty("审批流程模型ID")
    private Long instanceId;

    /** 素材列表 */
    @ApiModelProperty("素材列表")
    private List<AdMaterialSaveItem> materials;

    /**
     * 素材保存项（内部类）
     */
    @Getter
    @Setter
    @ToString
    @ApiModel("广告素材保存项")
    public static class AdMaterialSaveItem {

        @ApiModelProperty("素材ID（更新时传）")
        private Long materialId;

        @NotBlank(message = "素材类型不能为空")
        @ApiModelProperty("素材类型：image/video/text/link")
        private String materialType;

        @ApiModelProperty("素材名称")
        private String materialName;

        @ApiModelProperty("素材URL")
        private String materialUrl;

        @ApiModelProperty("尺寸规格")
        private String materialSize;

        @ApiModelProperty("费用类型：cpc/cpm/cpa/fixed")
        private String costType;

        @ApiModelProperty("费用金额（原币）")
        private BigDecimal costAmount;

        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        @ApiModelProperty("计划开始日期")
        private Date planStartDate;

        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        @ApiModelProperty("计划结束日期")
        private Date planEndDate;

        @ApiModelProperty("备注")
        private String remark;

        @ApiModelProperty("投放终端：pc-电脑端，mobile-移动端，pc_mobile-电脑+移动")
        private String terminal;

        @ApiModelProperty("排序号")
        private Integer sortOrder;
    }
}
