package com.huake.erp.pm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 发料单查询条件
 *
 * @author heyangyang
 * @since 2025-08-20
 */

@Getter
@Setter
public class PmOutsourcingIssueReqVo extends PageVO implements Serializable {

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

    @ApiModelProperty("协作人多选")
    private List<Long> cooperationByList;

    @ApiModelProperty("委外制单人多选")
    private List<Long> sourceOrderPreparedByList;

    @ApiModelProperty("委外部门多选")
    private List<Long> outsourcingDeptIdList;

    @ApiModelProperty("销售类型多选")
    private List<Integer> saleTypeList;

    @ApiModelProperty("审核状态多选")
    private List<Integer> flowStatusList;

    @ApiModelProperty("销售制单人多选")
    private List<Long> saleCreateByList;

    @ApiModelProperty("创建人多选")
    private List<Long> createByList;

    @ApiModelProperty("出库状态多选")
    private List<Integer> shipmentStatusList;

    @ApiModelProperty("单据日期排序 asc 升序 desc 降序")
    private String billDateSort;

    @ApiModelProperty(value = "创建时间排序 asc 升序  desc降序")
    private String createTimeSort;

}
