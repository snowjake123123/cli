package com.huake.erp.business.vo.req.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 采购询价单列表查询入参
 *
 * @author kimi
 * @since 2026-01-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "InqPurInquirySheetQueryReqVo", description = "采购询价单列表查询入参")
public class InqPurInquirySheetQueryVo extends PageVO {
    /**
     * 红旗标记（0：正常，1：红旗）
     */
    @ApiModelProperty(value = "红旗标记（0：正常，1：红旗）")
    private Integer redFlag;
    /**
     * 列表页签
     */
    @ApiModelProperty(value = "列表页签, 0我的，1团队")
    private Integer tab;

    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private boolean allowOtherQuotations;

    /**
     * 单据状态漏斗
     */
    @ApiModelProperty(value = "单据状态漏斗")
    private List<Integer> sheetStatus;

    /**
     * 报价状态漏斗（0：未报价，1：部分报价，2：已报价）
     */
    @ApiModelProperty(value = "报价状态漏斗（0：未报价，1：部分报价，2：已报价）")
    private List<Integer> quotationStatus;

    /**
     * 单据日期-开始
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "单据日期-开始")
    private Date sheetTimeStart;

    /**
     * 单据日期-结束
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "单据日期-结束")
    private Date sheetTimeEnd;

    /**
     * 销售询价人漏斗
     */
    @ApiModelProperty(value = "销售询价人漏斗")
    private List<Long> saleInquirerIds;
    /**
     * 创建人漏斗
     */
    @ApiModelProperty(value = "创建人漏斗")
    private List<Long> createdIds;
    /**
     * 参与人漏斗
     */
    @ApiModelProperty(value = "参与人漏斗")
    private List<Long> participantIds;
    /**
     * 采购负责人漏斗
     */
    @ApiModelProperty(value = "采购负责人漏斗")
    private List<Long> responsibleIds;
    /**
     * 创建时间排序
     */
    @ApiModelProperty(value = "创建时间排序")
    private Integer createDateSort;
    /**
     * 单据日期排序
     */
    @ApiModelProperty(value = "单据日期排序")
    private Integer sheetDateSort;
    /**
     * 采纳产品数排序
     */
    private Integer adoptedCountSort;

    /**
     * 来源筛选：1销售生成、2迁移、3手动新增单。
     */
    @ApiModelProperty(value = "来源筛选：1销售生成、2迁移、3手动新增单")
    private List<Integer> sources;

    /**
     * 手动新增单业务制单人筛选，不使用技术创建人代替。
     */
    @ApiModelProperty(value = "手动新增单制单人筛选")
    private List<Long> preparedIds;

    /**
     * 服务端计算的手动新增单层级范围，禁止客户端提供。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private List<Long> personalUserIds;
}
