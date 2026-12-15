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
 * 往来对账请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-08-30
 */
@Getter
@Setter
@ToString
@ApiModel("往来对账请求参数实体类")
public class FmsAccountReconciliationReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 4869328758153556256L;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("单据日期排序标记；0:降序，1:升序")
    private Integer sortMark;

    @ApiModelProperty("采购类型：0：出口采购 1：内销采购 2：库存采购 3：其他采购")
    private List<Integer> purchaseTypes;

    @ApiModelProperty("单据状态 1:未完成，2：执行中，3：已完成，4：已作废")
    private List<Integer> purchaseStatus;

    @ApiModelProperty("入库状态")
    private Integer entryStatus;

}
