package com.huake.erp.business.vo.resp.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 可合并询价单候选。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "可合并询价单候选")
public class InqPurInquiryMergeCandidateRespVo {

    /**
     * 采购询价单。
     */
    @ApiModelProperty(value = "采购询价单")
    private Long inquiryId;

    /**
     * 单据编号。
     */
    @ApiModelProperty(value = "单据编号")
    private String sheetCode;

    /**
     * 1销售生成、2迁移、3手动新增单。
     */
    @ApiModelProperty(value = "1销售生成、2迁移、3手动新增单")
    private Integer source;

    /**
     * 手动新增单制单人。
     */
    @ApiModelProperty(value = "手动新增单制单人")
    private Long preparedBy;

    /**
     * 制单人姓名快照。
     */
    @ApiModelProperty(value = "制单人姓名快照")
    private String preparedName;

    /**
     * 单据日期。
     */
    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    /**
     * 销售源单编号。
     */
    @ApiModelProperty(value = "销售源单编号")
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private String sourceOrderCode;

    /**
     * 销售源单ID。
     */
    @ApiModelProperty(value = "销售源单ID")
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private Long sourceOrderId;

    /**
     * 报价状态，沿用采购询价单状态字典。
     */
    @ApiModelProperty(value = "报价状态，沿用采购询价单状态字典")
    private Integer quotationStatus;

    /**
     * 销售询价人姓名；手动新增单为空。
     */
    @ApiModelProperty(value = "销售询价人姓名；手动新增单为空")
    private String saleInquirerName;

    /**
     * 保留单参与人姓名摘要，去重后用逗号分隔。
     */
    @ApiModelProperty(value = "参与人姓名摘要，逗号分隔")
    private String participantNames;

    /**
     * 保留单全部产品卡的采购负责人姓名，去重后用逗号分隔。
     */
    @ApiModelProperty(value = "全部产品卡采购负责人，逗号分隔")
    private String responsiblePersons;

    /**
     * 1候选保留、2候选迁入、3双方可交换。
     */
    @ApiModelProperty(value = "1候选保留、2候选迁入、3双方可交换")
    private Integer direction;
}
