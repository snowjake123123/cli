package com.huake.erp.crm.vo.resp.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * app端获取客户档案菜单信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-25
 */
@Getter
@Setter
@ToString
@ApiModel("app端获取客户档案菜单信息响应实体类")
public class EmailCrmMenuRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 5498920441808207218L;

    @ApiModelProperty("菜单类型")
    private Integer type;

    @ApiModelProperty("菜单下客户数量")
    private Long number;

}
