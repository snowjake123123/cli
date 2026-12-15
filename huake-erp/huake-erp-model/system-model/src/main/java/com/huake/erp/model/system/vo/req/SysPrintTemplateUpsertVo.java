package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.system.entity.SysPrintTemplate;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 新增/修改模板信息
 *
 * @author heyangyang
 * @since 2024-03-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@NoArgsConstructor
public class SysPrintTemplateUpsertVo extends SysPrintTemplate {

    @Serial
    private static final long serialVersionUID = 253081226232579871L;

    @ApiModelProperty("附件信息")
    private BizFileReq fileReq;

}
