package com.huake.erp.bp.vo.req;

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
 * 承运记录查询条件实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-20
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("承运记录查询条件实体类")
public class BpCarrierRecordReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -8376984286263832907L;

    @ApiModelProperty("承运商id")
    private Long id;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("单据类型")
    private List<Integer> billTypes;

    @ApiModelProperty("业务类型")
    private List<Integer> businessTypes;

    @ApiModelProperty("结算类型")
    private List<Long> settlementMethodId;

    @ApiModelProperty("单据日期排序标记，1：降序，2：升序")
    private Integer sortBillDate;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("业务类型是否包含空")
    private Boolean businessTypeContainSpace;


}
