package com.huake.erp.business.vo.req.inq;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 销售询价单分页查询参数
 *
 * @author heyangyang
 * @since 2026-01-12
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class InqSaleInquiryProductPageReqVo extends PageVO implements Serializable {

    @ApiModelProperty("询价单id")
    private Long inquiryId;

    @ApiModelProperty(value = "创建时间排序")
    private String createTimeSort;

    @ApiModelProperty(value = "查询数据查找 1. 未询价 2.待报价 3.已报价 4.有推荐")
    private List<Integer> cartTypeList;

}
