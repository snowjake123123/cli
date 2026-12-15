package com.huake.erp.crm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 客户档案TAB页-售后记录列表请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-02-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("客户档案TAB页-售后记录列表请求参数实体类")
public class CrmAfterSalesRecordReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -8859491445011602909L;

    @ApiModelProperty("客户id")
    private Long id;

    @ApiModelProperty("单据类型")
    private List<Integer> billTypes;

    @ApiModelProperty("单据状态")
    private List<Integer> billStatus;

    @ApiModelProperty("审核状态")
    private List<Integer> flowStatus;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("排序标记；0:降序，1:升序")
    private String sortMark = "0";

}
