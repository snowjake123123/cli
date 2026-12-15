package com.huake.erp.fms.vo.req;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 对账筛选条件
 *
 * @author kimi
 * @since 2024-04-16
 **/
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "对账筛选条件")
public class FmsInvReconciliationStatisticsReqVo extends PageVO implements Serializable {

    @ApiModelProperty("出库对账用，开始时间")
    private Date startTime;

    @ApiModelProperty("出库对账用，结束时间")
    private Date endTime;

    @ApiModelProperty(value = "对账类型，0库存对账 1出库对账", hidden = true)
    private Integer type = 0;

    @ApiModelProperty(value = "期初库存，0全部  1为零 2不为零")
    private Integer beginInventory = 0;

    @ApiModelProperty(value = "本期入库，0全部  1为零 2不为零")
    private Integer inInventory = 0;

    @ApiModelProperty(value = "本期出库，0全部  1为零 2不为零")
    private Integer outInventory = 0;

    @ApiModelProperty(value = "期末库存，0全部  1为零 2不为零")
    private Integer endInventory = 0;

    @ApiModelProperty(hidden = true)
    private List<Integer> whsTypes = CollUtil.toList(1, 2, 3);

    @ApiModelProperty(hidden = true)
    private List<String> paramList = CollUtil.newArrayList();

    @ApiModelProperty(hidden = true)
    private List<Long> saleIds = CollUtil.newArrayList();


    public Date getStartTime() {
        if (Objects.nonNull(this.startTime)) {
            return DateUtil.beginOfDay(this.startTime);
        }
        return this.startTime;
    }

    public Date getEndTime() {
        if (Objects.nonNull(this.endTime)) {
            return DateUtil.endOfDay(this.endTime);
        }
        return this.endTime;
    }

}
