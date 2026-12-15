package com.huake.erp.fms.declaration.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 关联收款单弹框-收款单列表查询参数。
 * 数据范围：当前组织、单据状态已完成、剩余可核销金额大于0。
 */
@Getter
@Setter
public class WriteOffReceiptPageReqVo extends PageVO {

    @ApiModelProperty("组织ID，由后端填充")
    private Long orgId;

    @ApiModelProperty("收款人多选，来自收款人漏斗")
    private List<Long> receiptorIdList;
}
