package com.huake.erp.business.vo.req.purchase;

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
 * 采购询价单查询列表参数实体类
 *
 * @author xiaokang
 * @since 2025-02-19
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购询价单查询列表参数实体类")
public class BizPurInquirySheetReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1143265728410935313L;

    @ApiModelProperty("采购询价单单据状态")
    private List<Integer> sheetStatus;

    @ApiModelProperty("销售询价单单据状态")
    private List<Integer> saleSheetStatus;

    @ApiModelProperty("排序标记；0:默认，1，升序")
    private Integer sortMark;

    @ApiModelProperty("创建时间排序标记；0:默认，1，升序")
    private Integer sortCreateTimeMark;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("协作人id")
    private List<Long> cooperationUserIds;

    @ApiModelProperty("创建人id")
    private List<Long> createUserIds;

    @ApiModelProperty(value = "创建人", hidden = true)
    private Long createBy;

    @ApiModelProperty(value = "询价人id")
    private List<Long> preparedUserIds;

    @ApiModelProperty("报价状态")
    private List<Integer> quotationStatuses;

}
