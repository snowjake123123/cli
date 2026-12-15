package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.system.entity.SysPrintBillSetUp;
import com.huake.erp.model.system.entity.SysPrintTemplate;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 单据打印设置返回类
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@Setter
@Getter
public class SysPrintBillSetUpRespVo extends SysPrintBillSetUp {

    /**
     * 默认的模板
     */
    @ApiModelProperty(value = "默认模板, 不存在,打印设置的时候选择打印模板，否则显示模板名称以及语言版本")
    private SysPrintTemplate template;

    @ApiModelProperty("模板类型 1申报要素 2报关委托书 3装箱单 4商业发票 5报关单 6报关合同")
    private Integer templateDocumentType;
}
