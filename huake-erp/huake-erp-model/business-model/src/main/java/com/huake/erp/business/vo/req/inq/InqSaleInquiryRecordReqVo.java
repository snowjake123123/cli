package com.huake.erp.business.vo.req.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 客户档案/产品档案-询价单记录列表分页查询VO
 *
 * @author xiaokang
 * @since 2026-01-12
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "客户档案/产品档案-询价单记录列表分页查询VO")
public class InqSaleInquiryRecordReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 2282317693022453971L;

    @ApiModelProperty(value = "客户id")
    private Long customerId;

    @ApiModelProperty(value = "产品id")
    private Long productId;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty(value = "单据状态 0-咨询中 1-已完成")
    private List<Integer> sheetStatus;

    @ApiModelProperty(value = "报价状态 0-未报价、1-部分报价、2-已报价")
    private List<Integer> quotationStatus;

    @ApiModelProperty(value = "创建时间排序 asc 升序 desc 降序")
    private String sheetTimeSort;

}
