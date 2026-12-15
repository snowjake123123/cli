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
 * 待询价产品选单加入请求Vo
 *
 * @author lwk
 * @date 2025/07/09
 */
@Getter
@Setter
@ToString
@ApiModel("待询价产品选单加入请求Vo")
public class BizTodoInquiryJoinReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4387790657215342255L;

    @ApiModelProperty("待询价产品id")
    private List<Long> ids;

    @ApiModelProperty("采购询价单id")
    private Long purInquiryId;
}
