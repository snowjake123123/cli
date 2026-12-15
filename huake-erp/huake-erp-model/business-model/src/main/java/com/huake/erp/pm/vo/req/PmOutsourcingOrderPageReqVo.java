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
 * 委外订单查询条件
 *
 * @author heyangyang
 * @since 2025-08-06
 */

@Getter
@Setter
public class PmOutsourcingOrderPageReqVo extends PageVO implements Serializable {

    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("单据状态多选")
    private List<Integer> billStatusList;

    @ApiModelProperty("审核状态多选")
    private List<Integer> flowStateList;

    @ApiModelProperty("源单类型")
    private List<Integer> sourceOrderTypeList;

    @ApiModelProperty("发料状态")
    private List<Integer> issueMaterialStatusList;

    @ApiModelProperty("入库状态")
    private List<Integer> entryStatusList;

    @ApiModelProperty("付款状态")
    private List<Integer> paymentStatusList;

    @ApiModelProperty("制单人")
    private List<Long> preparedByList;

    @ApiModelProperty("协作人")
    private List<Long> cooperationByList;

    @ApiModelProperty("委外部门")
    private List<Long> outsourcingDeptIdList;

    @ApiModelProperty("委外单位")
    private List<Long> supplierIdList;

    @ApiModelProperty("源制单人")
    private List<Long> sourceOrderPreparedByList;

    @ApiModelProperty("创建人")
    private List<Long> createByList;



    @ApiModelProperty("单据日期排序 asc 升序 desc 降序")
    private String billDateSort;

    @ApiModelProperty(value = "预计交货日期 asc 升序  desc降序")
    private String estimatedDeliveryDateSort;

    @ApiModelProperty(value = "创建时间排序 asc 升序  desc降序")
    private String createTimeSort;

}
