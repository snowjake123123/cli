package com.huake.erp.crm.vo.resp.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * app端客户档案联系人信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-23
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel("app端客户档案联系人信息响应实体类")
public class EmailCrmInfoRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4874522229377441327L;

    @ApiModelProperty("客户id")
    private Long id;

    @ApiModelProperty("客户姓名")
    private String name;

    @ApiModelProperty("客户联系人邮件id")
    private Long mailId;

    @ApiModelProperty("客户联系人邮件地址")
    private String mail;

}
