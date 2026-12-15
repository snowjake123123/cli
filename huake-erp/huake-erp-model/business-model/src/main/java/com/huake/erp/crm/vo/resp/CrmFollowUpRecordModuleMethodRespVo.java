package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 客户跟进记录模板跟进方式返回
 *
 * @author heyangyang
 * @since 2025-02-26
 */
@Setter
@Getter
public class CrmFollowUpRecordModuleMethodRespVo implements Serializable {

    /**
     * 跟进方式名称
     */
    @ApiModelProperty("跟进方式名称")
    private String followUpModeName;

    /**
     * 数量
     */
    @ApiModelProperty("数量")
    private Integer count;

}
