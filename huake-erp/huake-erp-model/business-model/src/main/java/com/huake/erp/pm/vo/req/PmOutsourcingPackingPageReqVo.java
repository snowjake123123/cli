package com.huake.erp.pm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-21
 */
@Getter
@Setter
@ApiModel(value = "委外拣配单分页查询入参")
public class PmOutsourcingPackingPageReqVo extends PageVO {

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty(value = "单据状态多选")
    private List<Integer> billStatusList;

    @ApiModelProperty(value = "审核状态多选")
    private List<Integer> flowStatusList;

    @ApiModelProperty(value = "制单人id列表")
    private List<Long> preparedByList;

    @ApiModelProperty(value = "协作人id列表")
    private List<Long> cooperationByList;

    @ApiModelProperty(value = "源制单人id列表")
    private List<Long> sourceOrderPreparedByList;

    @ApiModelProperty(value = "承运商id列表")
    private List<Long> carrierIdList;

    @ApiModelProperty(value = "检验状态")
    private List<Integer> checkStatusList;

    @ApiModelProperty(value = "创建人id列表")
    private List<Long> createByList;

    private Long orgId;


    @ApiModelProperty("单据日期排序 asc 升序 desc 降序")
    private String billDateSort;

    @ApiModelProperty(value = "创建时间排序 asc 升序  desc降序")
    private String createTimeSort;

}
