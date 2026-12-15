package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 待询价产品分配请求Vo
 *
 * @author lwk
 * @date 2025/07/09
 */
@Getter
@Setter
@ToString
@ApiModel("待询价产品分配请求Vo")
public class BizTodoInquiryAllotReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4387790657215342255L;

    @ApiModelProperty("待询价产品id")
    private List<Long> ids;

    @ApiModelProperty("分配人id")
    private Long allotBy;
}
