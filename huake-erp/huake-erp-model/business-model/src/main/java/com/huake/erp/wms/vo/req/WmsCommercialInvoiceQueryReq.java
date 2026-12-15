package com.huake.erp.wms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 商业发票查询入参
 *
 * @author jiangzc
 * @since 2023-05-31
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("商业发票查询入参")
public class WmsCommercialInvoiceQueryReq extends PageVO {


    private static final long serialVersionUID = 3676071428628464417L;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty(value = "单据日期排序标记 0:降序，1:升序")
    private Integer orderDateSortMark;

    @ApiModelProperty(value = "合同排序标记 0:降序，1:升序")
    private Integer sourceContractDateSortMark;

    @ApiModelProperty(value = "发票日期排序标记 0:降序，1:升序")
    private Integer invoiceDateSortMark;

    @ApiModelProperty(value = "单据状态")
    private List<Integer> billStatus;

    @ApiModelProperty(value = "打印状态")
    private List<Integer> printStatus;


}
