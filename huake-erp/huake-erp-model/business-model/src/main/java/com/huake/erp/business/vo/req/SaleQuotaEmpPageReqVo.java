package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SaleQuotaEmpPageReqVo", description = "员工目标分页查询条件")
public class SaleQuotaEmpPageReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("年份")
    private Integer year;

    @ApiModelProperty("月份（1-12）")
    private Integer month;

    @ApiModelProperty("目标类型(1-年,2-月)")
    private Integer type;

    @ApiModelProperty("部门ID列表")
    private List<Long> deptIds;

    @ApiModelProperty("员工ID列表")
    private List<Long> userIds;

    @ApiModelProperty("搜索关键词（员工姓名/部门名称）")
    private String keyword;

    @ApiModelProperty("员工状态")
    private List<Integer> userStatus;

    @ApiModelProperty("员工目标状态：0正常，1已离职，2已调岗")
    private List<Integer> empStatuses;

    @ApiModelProperty(value = "主键id集合", hidden = true)
    private List<Long> ids;
}
