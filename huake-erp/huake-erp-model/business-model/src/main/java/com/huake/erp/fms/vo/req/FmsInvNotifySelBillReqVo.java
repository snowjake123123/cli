package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 开票通知单选单请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-14
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("开票通知单选单请求参数实体类")
public class FmsInvNotifySelBillReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -7606442495653245602L;

    @ApiModelProperty(value = "业务伙伴id ")
    private Long businessPartnerId;

    @ApiModelProperty("采购订单id")
    private Long purchaseId;

    @ApiModelProperty(value = "制单人")
    private List<Long> creators;

    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

}
