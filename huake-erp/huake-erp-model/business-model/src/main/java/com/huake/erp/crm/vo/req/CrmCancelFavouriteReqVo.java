package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 客户取消收藏请求参数
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-03-11
 */
@Getter
@Setter
@ToString
@ApiModel("客户取消收藏请求参数")
public class CrmCancelFavouriteReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -3157762219000026705L;

    @ApiModelProperty("客户id")
    private Long crmId;

    @ApiModelProperty("收藏人id")
    private Long favouriteUserId;

}
