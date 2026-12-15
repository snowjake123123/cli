package com.huake.erp.common.vo.resp;

import com.huake.erp.model.system.entity.SysContact;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 档案联系人返回数据
 *
 * @author heyangyang
 * @since 2025-12-03
 */

@Getter
@Setter
public class ArchiveActiveContactRespVo extends SysContact implements Serializable {

    @ApiModelProperty("whatsapp")
    private String whatsApp;

    @ApiModelProperty("手机号")
    private String phone;

    @ApiModelProperty("relationStatus类型：0:主关联 1 普通关联 2 无关联")
    private Integer relationStatus;

}
