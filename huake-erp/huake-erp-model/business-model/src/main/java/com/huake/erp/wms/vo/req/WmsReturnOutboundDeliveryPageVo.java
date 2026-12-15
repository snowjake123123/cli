package com.huake.erp.wms.vo.req;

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
 * 生成出库单列表查询 入参信息
 *
 * @author xiaokang
 * @since 2023-05-04
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class WmsReturnOutboundDeliveryPageVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 905197095866244196L;

    @ApiModelProperty("单据开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("单据结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("业务类型 集合")
    private List<Integer> businessTypeList;
    /**
     * 物流结算单选择源单模糊查询
     */
    @ApiModelProperty("物流结算单选择源单模糊查询")
    private String downKeyword;

    @ApiModelProperty("单据状态 数组  0未出库 1部分出库 2已出库")
    private List<Integer> billStatuses;

    @ApiModelProperty("审核状态 集合")
    private List<Integer> flowStatusList;

    @ApiModelProperty("制单人集合")
    private List<Long> preparedByList;

    @ApiModelProperty("制单人集合")
    private List<Long> cooperationByList;

    @ApiModelProperty("销售制单人集合")
    private List<Long> salePreparedByList;

    @ApiModelProperty("创建人集合")
    private List<Long> createByList;

}

