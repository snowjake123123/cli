package com.huake.erp.business.vo.resp.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 采购询价详情所需字段，避免暴露持久化实体。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "采购询价详情")
public class InqPurInquiryDetailRespVo {

    /**
     * 采购询价单主键。
     */
    @ApiModelProperty(value = "采购询价单主键")
    private Long inquiryId;

    /**
     * 单据编号。
     */
    @ApiModelProperty(value = "单据编号")
    private String sheetCode;

    /**
     * 本人红旗标记。
     */
    @ApiModelProperty(value = "本人红旗标记")
    private Boolean redFlag;

    /**
     * 单据日期。
     */
    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    /**
     * 单据状态，手动新增单为空。
     */
    @ApiModelProperty(value = "单据状态，手动新增单为空")
    private Integer sheetStatus;

    /**
     * 报价状态，手动新增单为空。
     */
    @ApiModelProperty(value = "报价状态，手动新增单为空")
    private Integer quotationStatus;

    /**
     * 产品卡片数。
     */
    @ApiModelProperty(value = "产品卡片数")
    private Integer totalProductCount;

    /**
     * 已报价产品数。
     */
    @ApiModelProperty(value = "已报价产品数")
    private Integer quotedProductCount;

    /**
     * 销售来源主键。
     */
    @ApiModelProperty(value = "销售来源主键")
    private Long sourceOrderId;

    /**
     * 销售来源编号。
     */
    @ApiModelProperty(value = "销售来源编号")
    private String sourceOrderCode;

    /**
     * 销售询价人主键。
     */
    @ApiModelProperty(value = "销售询价人主键")
    private Long saleInquirerId;

    /**
     * 销售询价人。
     */
    @ApiModelProperty(value = "销售询价人")
    private String saleInquirerName;

    /**
     * 客户主键。
     */
    @ApiModelProperty(value = "客户主键")
    private Long customerId;

    /**
     * 原始客户主键。
     */
    @ApiModelProperty(value = "原始客户主键")
    private Long originalCustomerId;

    /**
     * 客户编码。
     */
    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    /**
     * 国家主键。
     */
    @ApiModelProperty(value = "国家主键")
    private Integer countryId;

    /**
     * 国家名称。
     */
    @ApiModelProperty(value = "国家名称")
    private String countryName;

    /**
     * 来源：1销售生成，2迁移，3手动新增单。
     */
    @ApiModelProperty(value = "来源：1销售生成，2迁移，3手动新增单")
    private Integer source;

    /**
     * 手动新增单制单人主键。
     */
    @ApiModelProperty(value = "手动新增单制单人主键")
    private Long preparedBy;

    /**
     * 手动新增单制单人姓名。
     */
    @ApiModelProperty(value = "手动新增单制单人姓名")
    private String preparedName;

    /**
     * 聊天群主键。
     */
    @ApiModelProperty(value = "聊天群主键")
    private Long chatGroupId;

    /**
     * 参与人。
     */
    @ApiModelProperty(value = "参与人")
    private List<InqInquiryParticipantRespVo> participants;

    /**
     * 整单管理能力。
     */
    @ApiModelProperty(value = "整单管理能力")
    private Boolean operatorFlag;

    /**
     * 是否手动新增单。
     */
    @ApiModelProperty(value = "是否手动新增单")
    private Boolean personal;

    /**
     * 允许保存手动新增单资料。
     */
    @ApiModelProperty(value = "允许保存手动新增单资料")
    private Boolean canEditPersonal;

    /**
     * 允许发起合并。
     */
    @ApiModelProperty(value = "允许发起合并")
    private Boolean canMerge;

    /**
     * 允许进入正式报价。
     */
    @ApiModelProperty(value = "允许进入正式报价")
    private Boolean canQuotation;

    /**
     * 允许采购推荐。
     */
    @ApiModelProperty(value = "允许采购推荐")
    private Boolean canRecommend;
    @ApiModelProperty(value = "创建人")
    private Long createBy;
    @ApiModelProperty(value = "创建人姓名")
    private String createName;
    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

}
