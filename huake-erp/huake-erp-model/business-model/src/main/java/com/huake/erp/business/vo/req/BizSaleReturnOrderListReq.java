package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 销售退货单-列表查询条件
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString
@ApiModel(value = "BizSaleReturnOrderListReq", description = "销售退货单-列表查询条件")
public class BizSaleReturnOrderListReq extends PageVO {
    private static final long serialVersionUID = -1625616428557712707L;

    @ApiModelProperty(value = "单据开始日期", notes = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty(value = "单据结束日期", notes = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty(value = "单据状态 1-未完成 3-已完成", notes = "1-未完成 2-执行中 3-已完成")
    private List<Integer> billStatusList;

    @ApiModelProperty(value = "审核状态 0-待审核 1-审核通过 2-审核驳回 4-未提交")
    private List<Integer> flowStateList;

    @ApiModelProperty(value = "入库状态 0-未入库 1-部分入库 2-已入库")
    private List<Integer> entryStatusList;

    @ApiModelProperty(value = "排序字段， 以返回参数字段名作为输入，为空时默认排序", notes = "例: 以单据日期降序， sort='billDate'，order=1")
    private String sort;

    @ApiModelProperty(value = "排序方式，0-升序 1-降序", notes = "0-升序 1-降序")
    private Integer order;
}
