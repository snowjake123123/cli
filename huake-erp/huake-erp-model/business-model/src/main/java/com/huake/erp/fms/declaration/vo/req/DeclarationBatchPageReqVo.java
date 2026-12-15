package com.huake.erp.fms.declaration.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 退税申报批次分页查询参数。
 */
@Getter
@Setter
public class DeclarationBatchPageReqVo extends PageVO {

    @ApiModelProperty("到账状态多选：0-未到账，1-部分到账，2-全部到账")
    private List<Integer> arrivalStatusList;

    @ApiModelProperty("申报人多选，来自申报人漏斗")
    private List<Long> declarationIdList;

    @ApiModelProperty("日期类型：0-申报日期，1-创建日期")
    private Integer dateType = 0;

    @ApiModelProperty("筛选开始日期，按 dateType 解释")
    private Date startDate;

    @ApiModelProperty("筛选结束日期，按 dateType 解释")
    private Date endDate;
}
