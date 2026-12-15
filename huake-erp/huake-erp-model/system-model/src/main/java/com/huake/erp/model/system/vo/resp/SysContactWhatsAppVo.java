package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.system.entity.SysContact;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 返回数据联系人带whatsapp数据
 *
 * @author heyangyang
 * @since 2025-11-24
 */

@Getter
@Setter
public class SysContactWhatsAppVo extends SysContact implements Serializable {

    @ApiModelProperty("field_id")
    private Long fieldId;

    @ApiModelProperty("field_value")
    private String fieldValue;

}
