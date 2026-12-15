package com.huake.erp.business.vo.req.inq;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import javax.validation.constraints.Min;
import javax.validation.constraints.Max;

import lombok.Getter;
import lombok.Setter;

/**
 * 采购询价合并候选分页。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "采购询价合并候选分页")
public class InqPurInquiryMergeCandidatePageReqVo extends PageVO {

    /**
     * 当前询价单。
     */
    @ApiModelProperty(value = "当前询价单")
    @NotNull
    @Positive
    private Long currentInquiryId;

    /**
     * 来源页签：1销售生成、3手动新增单；不传查询所有允许组合的来源。
     */
    @ApiModelProperty(value = "来源页签：1销售生成、3手动新增单；不传查询全部")
    private Integer source;

    /**
     * 单据日期排序：0降序、1升序；默认降序，相同日期按主键排序。
     */
    @ApiModelProperty(value = "单据日期排序：0降序、1升序；默认降序")
    @Min(0)
    @Max(1)
    private Integer sheetDateSort;
}
