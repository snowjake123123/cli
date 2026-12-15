package com.huake.erp.business.vo.req.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 销售询价单查询条件
 *
 * @author heyangyang
 * @since 2026-01-08
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class InqSaleInquiryPageReqVo extends PageVO implements Serializable {

    @ApiModelProperty(value = "查询范围 1 我的 2 全部")
    private Integer type;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "单据日期-开始")
    private Date sheetTimeStart;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "单据日期-结束")
    private Date sheetTimeEnd;

    @ApiModelProperty(value = "红旗标记（0：正常，1：红旗）")
    private Integer redFlag;

    @ApiModelProperty(value = "单据状态漏斗")
    private List<Integer> sheetStatusList;

    @ApiModelProperty(value = "询价人漏斗")
    private List<Long> preparedByList;

    @ApiModelProperty(value = "报价状态漏斗")
    private List<Integer> quotationStatusList;

    @ApiModelProperty("成交状态漏斗")
    private List<String> dealStatusList;

    @ApiModelProperty("参与人漏斗")
    private List<Long> participantList;

    @ApiModelProperty("创建人漏斗")
    private List<Long> createByList;

    @ApiModelProperty("报价次数排序")
    private String quotationCountSort;

    @ApiModelProperty(value = "创建时间排序")
    private String createTimeSort;

    @ApiModelProperty(value = "更新时间排序")
    private String updateTimeSort;

    @ApiModelProperty(value = "单据日期排序")
    private String sheetTimeSort;
}
