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
 * 快递运输 搜索入参
 *
 * @author xiaokang
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class WmsExpressTransSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 905197095866244196L;

    @ApiModelProperty("单据状态 1：未完成，2：执行中，3：已完成，4：已作废")
    private List<Integer> transStatus;

    @ApiModelProperty("结算类型ids")
    private List<Long> settlementMethodIdList;

    @ApiModelProperty("所属部门ids")
    private List<Long> deptIdList;

    @ApiModelProperty("制单人ids")
    private List<Long> createByList;

    @ApiModelProperty("承运商ids")
    private List<Long> carrierIdList;

    @ApiModelProperty("物流单号")
    private List<String> logisticsNoList;

    @ApiModelProperty("审核状态 集合")
    private List<Integer> approvalStatus;

    @ApiModelProperty("单据开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("单据结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("单据日期asc 升序  desc降序 默认降序")
    private String transDateSort;

}

