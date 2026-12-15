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
 * 委外出库分页数据请求接口
 *
 * @author heyangyang
 * @since 2025-08-23
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmOutsourcingOutboundPageReqVo对象", description = "委外出库分页列表数据请求")
public class PmOutsourcingOutboundPageReqVo extends PageVO implements Serializable {


    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("单据状态多选")
    private List<Integer> billStatusList;

    @ApiModelProperty("审核状态多选")
    private List<Integer> flowStatusList;

    @ApiModelProperty("制单人")
    private List<Long> preparedByList;

    @ApiModelProperty("协作人")
    private List<Long> cooperationByList;

    @ApiModelProperty("销售制单人多选")
    private List<Long> saleCreateByList;

    @ApiModelProperty("委外拣配制单人多选")
    private List<Long> sourceOrderPreparedByList;

    @ApiModelProperty("创建人多选")
    private List<Long> createByList;

    @ApiModelProperty("单据日期排序 asc 升序 desc 降序")
    private String billDateSort;

    @ApiModelProperty(value = "创建时间排序 asc 升序  desc降序")
    private String createTimeSort;

}
