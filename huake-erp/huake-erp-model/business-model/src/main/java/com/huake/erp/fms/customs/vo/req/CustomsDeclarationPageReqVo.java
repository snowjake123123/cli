package com.huake.erp.fms.customs.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 电子报关单分页查询参数。
 */
@Getter
@Setter
public class CustomsDeclarationPageReqVo extends PageVO {

    @ApiModelProperty("成交方式多选")
    private List<String> tradeTypeList;

    @ApiModelProperty("贸易方式多选")
    private List<String> tradeModeList;

    @ApiModelProperty("销售制单人 ID 多选")
    private List<Long> salesPreparedByList;

    @ApiModelProperty("客户 ID 多选")
    private List<Long> customerIdList;

    @ApiModelProperty("匹配状态多选：0-未匹配，1-部分匹配，2-全部匹配")
    private List<Integer> matchStatusList;

    @ApiModelProperty("申报状态多选：0-未申报，1-部分申报，2-全部申报")
    private List<Integer> declarationStatusList;

    @ApiModelProperty("创建人 ID 多选")
    private List<Long> createByList;

    @ApiModelProperty("出口日期开始")
    private Date exportDateStart;

    @ApiModelProperty("出口日期结束")
    private Date exportDateEnd;

    @ApiModelProperty("日期类型：0-出口日期，1-创建日期")
    private Integer dateType = 0;

    @ApiModelProperty("筛选开始日期，按 dateType 解释")
    private Date startDate;

    @ApiModelProperty("筛选结束日期，按 dateType 解释")
    private Date endDate;

    @ApiModelProperty("导入任务 ID")
    private Long importTaskId;
}
