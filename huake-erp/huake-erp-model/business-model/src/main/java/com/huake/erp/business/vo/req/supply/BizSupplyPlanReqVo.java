package com.huake.erp.business.vo.req.supply;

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
 * 供货计划单列表查询请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-04
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("供货计划单列表查询请求参数实体类")
public class BizSupplyPlanReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 2041234415968647052L;

    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("单据状态")
    private List<Integer> statuses;

    @ApiModelProperty("销售类型")
    private List<Integer> saleTypes;

    @ApiModelProperty("审核状态")
    private List<Integer> flowStatuses;

    @ApiModelProperty("排序，正序：asc，倒序：desc")
    private String sortMark;

    @ApiModelProperty(value = "创建人id集合")
    private List<Long> creatorIds;

    @ApiModelProperty("制单人ID集合")
    private List<Long> preparedIds;

    @ApiModelProperty("协作人ID集合")
    private List<Long> cooperationIds;

    @ApiModelProperty(value = "跟单员id")
    private List<Long> followerIds;

    @ApiModelProperty("是否模糊查询系统创建")
    private Boolean fuzzyQuerySystemCreate;

}
