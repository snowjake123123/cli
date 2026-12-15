package com.huake.erp.business.vo.req;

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
 * 销售询价单查询列表参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-23
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("销售询价单查询列表参数实体类")
public class BizSaleInquirySheetReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1143265728410935313L;

    @ApiModelProperty("成交状态")
    private List<Integer> dealStatus;

    @ApiModelProperty("排序字段")
    private String sortField;

    @ApiModelProperty("排序标记；asc升序 desc降序")
    private String sortMark;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("询价单高级搜索条件")
    private BizInquiryAdvancedReqVo advancedReqVo;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("单据状态")
    private List<Integer> sheetStatus;

    @ApiModelProperty("询价人ID集合")
    private List<Long> preparedIds;

    @ApiModelProperty("协作人ID集合")
    private List<Long> cooperationIds;

    @ApiModelProperty("创建人ID集合")
    private List<Long> creatorIds;

    @ApiModelProperty("客户分管人ID集合")
    private List<Long> customerManagerIds;

}
