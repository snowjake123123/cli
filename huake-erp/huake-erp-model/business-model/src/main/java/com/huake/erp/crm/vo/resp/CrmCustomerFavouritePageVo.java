package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 客户-我的收藏列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-03-05
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("客户-我的收藏列表响应实体类")
public class CrmCustomerFavouritePageVo extends CrmCustomerListVo {

    @Serial
    private static final long serialVersionUID = 3892816117925688493L;

    @ApiModelProperty("收藏时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date favouriteTime;

    @ApiModelProperty("收藏人姓名")
    private String favouriteUserName;

}
