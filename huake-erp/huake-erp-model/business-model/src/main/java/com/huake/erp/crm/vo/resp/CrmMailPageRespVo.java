package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 查询客户联系人邮箱相关邮件列表响应
 *
 * @author lwk
 * @date 2025/08/08
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "CrmMailPageRespVo", description = "CrmMailPageRespVo")
public class CrmMailPageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4291914947928496461L;


    /**
     * 邮件id
     */
    @ApiModelProperty("邮件id")
    private Long mailId;

    /**
     * 邮件类型（1发件、2收件）
     */
    @ApiModelProperty("邮件类型（1发件、2收件）")
    private Integer type;
}
