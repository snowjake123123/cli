package com.huake.erp.bp.vo.resp.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * app端邮件选择业务伙伴数据响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-17
 */
@Getter
@Setter
@ToString
@ApiModel("app端邮件选择业务伙伴数据响应实体类")
public class BpAppArchivesRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 3472249371230936999L;

    @ApiModelProperty("档案id")
    private Long id;

    @ApiModelProperty("档案编号")
    private String code;

    @ApiModelProperty("档案名称")
    private String name;

    @ApiModelProperty("默认联系人邮箱")
    private String mail;

}
