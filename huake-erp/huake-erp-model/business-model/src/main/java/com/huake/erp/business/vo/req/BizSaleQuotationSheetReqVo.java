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
 * 销售报价单列表查询条件实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-09
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("销售报价单列表查询条件实体类")
public class BizSaleQuotationSheetReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -5948577821875433694L;

    @ApiModelProperty("完成标记，0：已完成，1：未完成")
    private Integer accomplishFlag;

    @ApiModelProperty("单据状态: 1 未完成 2 执行中 3 已完成 4 已作废")
    private List<Integer> sheetStatuses;

    @ApiModelProperty("审核状态")
    private List<Integer> instanceStatuses;

    @ApiModelProperty("列表可见范围参数，前端不管")
    private List<Long> range;

    @ApiModelProperty("报价类型集合")
    private List<Integer> quotationTypeList;

    @ApiModelProperty("报价部门Id集合")
    private List<Long> quotationDeptIds;

    @ApiModelProperty("排序字段")
    private Integer sortField;

    @ApiModelProperty("排序字段(对应数据库)")
    private String sortFieldStr;

    @ApiModelProperty("排序标记；DESC:降序，ASC:升序")
    private String sortMark = "DESC";

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("高级查询条件")
    private BizQuotationAdvancedVo advancedVo;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "创建人id集合")
    private List<Long> creatorIds;

    @ApiModelProperty("报价人ID集合")
    private List<Long> preparedIds;

    @ApiModelProperty("协作人ID集合")
    private List<Long> cooperationIds;

    @ApiModelProperty("客户分管人ID集合")
    private List<Long> customerManagerIds;

}
