package com.huake.erp.business.vo.req;

import com.alibaba.fastjson2.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 销售订单分页获取数据
 *
 * @author heyangyang
 * @since 2023-05-30
 */
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString
@ApiModel("销售订单分页获取数据")
public class BizSaleOrderPageVo extends PageVO implements Serializable {

    @ApiModelProperty(value = "关键字匹配字段， 以返回数据字段名为输入")
    private List<String> keywordProperties;

    @ApiModelProperty(value = "单据日期 格式yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    /**
     * 单据日期结束
     */
    @ApiModelProperty(value = "单据日期结束 格式yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @JSONField(format = "yyyy-MM-dd")
    private Date documentDateEnd;

    /**
     * 销售订单类型 12-内销 13-出口，为空表示不限
     */
    @ApiModelProperty(value = "销售订单类型 12-内销 13-出口", notes = "为空表示不限")
    private Integer saleType;

    @ApiModelProperty(value = "是否赠品订单")
    private Boolean isGiveaway;
    /**
     * 收款状态 0 未收款 1 部分收款 2 已收款
     */
    @ApiModelProperty(value = "收款状态 0 未收款 1 部分收款 2 已收款")
    private List<Integer> receiptStatusList;

    /**
     * 入库状态: 0 未入库 1 部分入库 2 已入库
     */
    @ApiModelProperty(value = "入库状态: 0 未入库 1 部分入库 2 已入库")
    private List<Integer> warehousingStatusList;

    /**
     * 出运状态 0 未出运 1 部分出运  2 已出运
     */
    @ApiModelProperty(value = "出运状态 0 未出运 1 部分出运  2 已出运")
    private List<Integer> shipmentStatusList;

    /**
     * 审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空
     */
    @ApiModelProperty(value = "审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    private List<Integer> flowStateList;

    /**
     * 开票状态 0 未开票 1 部分开票  2 已开票
     */
    @ApiModelProperty(value = "开票状态 0 未开票 1 部分开票  2 已开票")
    private List<Integer> invoicingStatusList;

    /**
     * 实际开票状态 0 未开票 1 部分开票  2 已开票
     */
    @ApiModelProperty(value = "实际开票状态 0 未开票 1 部分开票  2 已开票")
    private List<Integer> invoicedStatusList;

    /**
     * 订单id
     */
    @ApiModelProperty(value = "订单id")
    private List<Long> ids;

    /**
     * 数据权限范围 0-所有 1-仅自己
     */
    @ApiModelProperty(value = "数据权限范围 0-所有 1-仅自己 2-团队", notes = "仅自己时，只能查询到当前用户所制的销售订单")
    private Integer permissionScope;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    private Long customerId;

    /**
     * 是否仅限可退货的销售订单 true-是 false-否 默认false
     */
    @ApiModelProperty(value = "是否仅限可退货的销售订单 true-是 false-否 默认false", hidden = true)
    private Boolean isOnlyReturnable = false;

    /**
     * 制单人ID
     */
    @ApiModelProperty(value = "制单人ID", hidden = true)
    private Long createBy;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    /**
     * 是否含税;0否 1 是
     */
    @ApiModelProperty(value = "是否含税", notes = "0否 1 是")
    private Boolean tax;

    /**
     * 单据状态 -1 作废中 1 未完成 2 执行中 3 已完成 4 已关闭 5 已作废 6 待认领 7 已认领
     */
    @ApiModelProperty(value = "单据状态 -1 作废中 1 未完成 2 执行中 3 已完成 4 已关闭 5 已作废 6 待认领 7 已认领")
    private List<Integer> documentStatusList;

    @ApiModelProperty(value = "供货类型：0:采购，1:生产 2：委外")
    private Integer supplierType;
}
