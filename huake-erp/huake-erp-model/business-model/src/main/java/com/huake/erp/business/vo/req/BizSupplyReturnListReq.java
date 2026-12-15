package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 采购/生产退货单-列表查询条件
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString
@ApiModel(value = "BizSupplyReturnListReq", description = "采购/生产退货单-列表查询条件")
public class BizSupplyReturnListReq extends PageVO {
    @Serial
    private static final long serialVersionUID = -1625616428557712707L;

    @ApiModelProperty(value = "关键字匹配字段， 以返回数据字段名为输入")
    @JsonIgnore
    private List<String> keywordProperties;

    @ApiModelProperty(value = "单据类型 42-采购 43-生产")
    @JsonIgnore
    private Integer billType;

    @ApiModelProperty(value = "单据开始日期", notes = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty(value = "单据结束日期", notes = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty(value = "单据状态 1-未完成 3-已完成", notes = "1-未完成 3-已完成")
    private List<Integer> billStatusList;

    @ApiModelProperty(value = "出库状态 0-未出库 1-部分出库 2-已出库")
    private List<Integer> outboundStatusList;

    @ApiModelProperty(value = "排序字段， 以返回参数字段名作为输入，为空时默认排序", notes = "例: 以单据日期降序， sort='billDate'，order=1")
    private String sort;

    @ApiModelProperty(value = "排序方式，0-升序 1-降序", notes = "0-升序 1-降序")
    private Integer order;
}
