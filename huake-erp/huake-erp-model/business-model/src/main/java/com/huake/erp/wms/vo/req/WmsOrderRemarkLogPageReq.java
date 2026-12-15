package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 单据传递执行记录分页查询
 *
 * @author zhangfan
 * @since 2024-04-16
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsOrderRemarkLogPageReq", description = "单据传递执行记录分页查询 VO")
public class WmsOrderRemarkLogPageReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 4336878839747480663L;

    @ApiModelProperty(value = "单据id")
    private Long orderId;

}


