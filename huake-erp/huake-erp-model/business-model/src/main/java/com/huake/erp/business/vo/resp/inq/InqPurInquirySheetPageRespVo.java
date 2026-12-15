package com.huake.erp.business.vo.resp.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 采购询价单列表查询返参
 *
 * @author kimi
 * @since 2026-01-07
 */
@Data
@ApiModel(value = "InqPurInquirySheetPageRespVo", description = "采购询价单列表查询返参")
public class InqPurInquirySheetPageRespVo {
    /**
     * 询价单主键ID
     */
    @ApiModelProperty(value = "询价单主键ID")
    private Long inquiryId;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String sheetCode;
    /**
     * 红旗标记（true：红旗，false：正常）
     */
    @ApiModelProperty(value = "红旗标记（true：红旗，false：正常）")
    private Boolean redFlag;
    /**
     * 未读消息数
     */
    @ApiModelProperty(value = "未读消息数")
    private Integer unreadMessageCount;
    /**
     * 单据日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "单据日期")
    private Date sheetTime;

    /**
     * 单据状态（0：未完成，1：已完成）
     */
    @ApiModelProperty(value = "单据状态（0：未完成，1：已完成）")
    private Integer sheetStatus;

    /**
     * 报价状态（0：未报价，1：部分报价，2：已报价）
     */
    @ApiModelProperty(value = "报价状态（0：未报价，1：部分报价，2：已报价）")
    private Integer quotationStatus;
    /**
     * 询价产品总数量
     */
    @ApiModelProperty(value = "询价产品总数量")
    private Integer totalProductCount;

    /**
     * 已报价产品数量
     */
    @ApiModelProperty(value = "已报价产品数量")
    private Integer quotedProductCount;
    
    @ApiModelProperty(value = "采纳产品数")
    private Integer adoptedCount;
    /**
     * 源单id
     */
    @ApiModelProperty(value = "源单id")
    private String sourceOrderId;
    /**
     * 源单编码（销售询价单号）
     */
    @ApiModelProperty(value = "源单编码（销售询价单号）")
    private String sourceOrderCode;

    /**
     * 客户编码
     */
    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    /**
     * 国家
     */
    @ApiModelProperty(value = "国家")
    private String country;
    /**
     * 销售询价人ID
     */
    @ApiModelProperty(value = "销售询价人ID")
    private Long saleInquirerId;

    /**
     * 销售询价人名称
     */
    @ApiModelProperty(value = "销售询价人名称")
    private String saleInquirerName;
    /**
     * 参与人名称
     */
    @ApiModelProperty(value = "参与人名称")
    private String participantNames;
    /**
     * 负责人名称数量
     */
    private String responsiblePersons;
    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "创建时间")
    private Date createTime;
    /**
     * 创建人
     */
    @ApiModelProperty(value = "创建人")
    private Long createBy;
    /**
     * 创建人名称
     */
    @ApiModelProperty(value = "创建人名称")
    private String createName;

    @ApiModelProperty(value = "来源 1销售生成 2迁移 3手动新增单")
    private Integer source;

    /**
     * 手动新增单业务制单人，历史正式来源可空。
     */
    @ApiModelProperty(value = "手动新增单制单人")
    private Long preparedBy;

    /**
     * 手动新增单制单人姓名快照。
     */
    @ApiModelProperty(value = "手动新增单制单人姓名")
    private String preparedName;
}
