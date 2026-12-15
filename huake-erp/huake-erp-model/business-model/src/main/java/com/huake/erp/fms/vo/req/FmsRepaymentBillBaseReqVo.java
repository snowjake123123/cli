package com.huake.erp.fms.vo.req;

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
 * 还款单列表查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("还款单列表查询参数实体类")
public class FmsRepaymentBillBaseReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -6436683051786667004L;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("单据状态")
    private List<Integer> billStatus;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("单据日期排序;1：降序，2：升序")
    private Integer billDateSort;

}
