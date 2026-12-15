package com.huake.erp.pm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 生产领料单分页查询条件
 *
 * @author heyangyang
 * @since 2025-07-21
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmProductionRequisitionReqVo", description = "生产领料单分页查询条件")
public class PmProductionRequisitionReqVo extends PageVO implements Serializable {

    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("单据状态多选")
    private List<Integer> billStatusList;

    @ApiModelProperty("制单人多选")
    private List<Long> preparedByList;

    @ApiModelProperty("生产员多选")
    private List<Long> sourceBillPreparedIdList;

    @ApiModelProperty("领料状态多选")
    private List<Integer> requisitionStatusList;

    @ApiModelProperty("领料部门多选")
    private List<Long> pickerDeptIdList;

    @ApiModelProperty("领料人多选")
    private List<Long> pickerByList;

    @ApiModelProperty("协作人多选")
    private List<Long> cooperationByList;

    @ApiModelProperty("创建人多选")
    private List<Long> createByList;

    @ApiModelProperty("审核状态多选")
    private List<Integer> flowStateList;

    @ApiModelProperty("单据日期排序 asc 升序 desc 降序")
    private String billDateSort;

    @ApiModelProperty(value = "创建日期排序 asc 升序  desc降序")
    private String createTimeSort;

}
