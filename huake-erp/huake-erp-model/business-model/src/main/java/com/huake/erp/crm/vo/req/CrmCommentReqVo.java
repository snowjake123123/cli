package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 客户点评信息查询参数实体类
 *
 * @author code-y
 * @version 1.0
 * @since 2022-11-30
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmCommentReqVo")
public class CrmCommentReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -430769094700764253L;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;

}
