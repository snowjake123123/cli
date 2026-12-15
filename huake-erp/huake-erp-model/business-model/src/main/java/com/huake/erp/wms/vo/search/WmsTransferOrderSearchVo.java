package com.huake.erp.wms.vo.search;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 库存调拨出库单、入库单 查询入参信息
 *
 * @author xiaokang
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class WmsTransferOrderSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 905197095866244196L;

    @ApiModelProperty("调拨状态 1-未完成 3-已完成")
    private List<Integer> orderStatus;

    @ApiModelProperty("审核状态 集合")
    private List<Integer> approvalStatus;

    @ApiModelProperty("单据开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("单据结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;


}

