package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 发票存根筛选条件
 *
 * @author kimi
 * @since 2026-06-11
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsInvoiceStubReqVo", description = "发票存根筛选条件")
public class FmsInvoiceStubReqVo extends PageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 开票日期开始
     */
    @ApiModelProperty("开票日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDateStart;

    /**
     * 开票日期结束
     */
    @ApiModelProperty("开票日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDateEnd;

    /**
     * 核销状态漏斗：0未核销 1部分核销 2已核销
     */
    @ApiModelProperty("核销状态漏斗：0未核销 1部分核销 2已核销")
    private List<Integer> writeOffStatusList;

    /**
     * 发票类型漏斗：1进项发票 2销项发票 3其他票据
     */
    @ApiModelProperty("发票类型漏斗：1进项发票 2销项发票 3其他票据")
    private List<Integer> invoiceTypeList;

    /**
     * 发票票种漏斗：1增值税普通发票 2增值税专用发票 3其他
     */
    @ApiModelProperty("发票票种漏斗：1增值税普通发票 2增值税专用发票 3其他")
    private List<Integer> invoiceKindList;
    /**
     * 发票来源：1电子发票服务平台 2增值税发票管理系统 3其他
     */
    @ApiModelProperty("发票来源：1电子发票服务平台 2增值税发票管理系统 3其他")
    private List<Integer> invoiceSourceList;
    /**
     * 来源业务类型漏斗：1手工 2导入 3差旅报销单 4进项发票 5销项发票
     */
    @ApiModelProperty("来源业务类型漏斗：1手工 2导入 3差旅报销单 4进项发票 5销项发票")
    private List<Integer> sourceBizTypeList;

    /**
     * 创建时间开始
     */
    @ApiModelProperty("创建时间开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createDateStart;

    /**
     * 创建时间结束
     */
    @ApiModelProperty("创建时间结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createDateEnd;

    /**
     * 开票人漏斗
     */
    @ApiModelProperty("开票人漏斗")
    private List<String> drawerNameList;

    /**
     * 销售方漏斗
     */
    @ApiModelProperty("销售方漏斗")
    private List<String> sellerNameList;

    /**
     * 购买方漏斗
     */
    @ApiModelProperty("购买方漏斗")
    private List<String> buyerNameList;

    /**
     * 是否正数发票漏斗：1是 0否
     */
    @ApiModelProperty("是否正数发票漏斗：1是 0否")
    private List<Integer> positiveFlagList;

    /**
     * 红冲状态漏斗：0未红冲
     */
    @ApiModelProperty("发票状态漏斗：0正常， 1红冲")
    private List<Integer> redReverseStatusList;

    /**
     * 创建人漏斗
     */
    @ApiModelProperty("创建人漏斗")
    private List<Long> creatorIdList;

    // ==================== 排序参数 0正序 1倒序 ====================

    /**
     * 开票日期排序 0正序 1倒序
     */
    @ApiModelProperty("开票日期排序 0正序 1倒序")
    private Integer invoiceDateSort;

    /**
     * 未核销金额排序 0正序 1倒序
     */
    @ApiModelProperty("未核销金额排序 0正序 1倒序")
    private Integer unwrittenOffAmountSort;

    /**
     * 已红冲金额排序 0正序 1倒序
     */
    @ApiModelProperty("已红冲金额排序 0正序 1倒序")
    private Integer redReversedAmountSort;

    /**
     * 价税合计排序 0正序 1倒序
     */
    @ApiModelProperty("价税合计排序 0正序 1倒序")
    private Integer totalAmountSort;

    /**
     * 税额排序 0正序 1倒序
     */
    @ApiModelProperty("税额合计排序 0正序 1倒序")
    private Integer taxAmountSort;
    /**
     * 金额（不含税）排序 0正序 1倒序
     */
    @ApiModelProperty("金额合计排序 0正序 1倒序")
    private Integer amountWithoutTaxSort;

    /**
     * 开票日期排序 0正序 1倒序
     */
    @ApiModelProperty("创建时间排序 0正序 1倒序")
    private Integer createDateSort;
    /**
     * 直属下级用户ID集合
     */
    @ApiModelProperty("直属下级用户ID集合")
    private Set<Long> subordinatesUserIdList;
}
