package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.system.entity.SysPrintSignatureSetUp;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 审批签名list数据返回
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@Getter
@Setter
public class SysPrintSignatureSetUpRespVo extends SysPrintSignatureSetUp {

    /**
     * 审核人姓名
     */
    @ApiModelProperty(value = "审核人姓名")
    private String realName;

}
