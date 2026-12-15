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
 * 借款单列表查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-12
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("借款单列表查询参数实体类")
public class FmsBorrowMoneyBillBaseReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -1663853895608667943L;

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


}
