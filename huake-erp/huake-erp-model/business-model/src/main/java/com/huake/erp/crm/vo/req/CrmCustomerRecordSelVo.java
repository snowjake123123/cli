package com.huake.erp.crm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 客户相关记录查询入参
 *
 * @author kimi
 * @since 2023-04-11
 **/

@EqualsAndHashCode(callSuper = true)
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "CrmCustomerBaseSelVo", description = "客户相关记录查询入参")
public class CrmCustomerRecordSelVo extends PageVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 456295801094376401L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @NotNull(message = "{NotNull.CrmCustomerRecordSelVo.customerId}")
    private Long customerId;

    @ApiModelProperty("单据状态")
    private List<Integer> sheetStatus;

    /**
     * 订单类型(12内销 13出口 135跨境 136在线)
     */
    @ApiModelProperty("订单类型(12内销 13出口 135跨境 136在线)")
    private List<Integer> orderTypes;

    @ApiModelProperty("成交状态")
    private List<Integer> dealStatus;

    @ApiModelProperty("业务类型")
    private List<Long> businessType;

    @ApiModelProperty("审批状态")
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
