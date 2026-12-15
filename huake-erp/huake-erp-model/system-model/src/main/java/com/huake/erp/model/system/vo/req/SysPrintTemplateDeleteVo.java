package com.huake.erp.model.system.vo.req;

import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 删除模板信息vo
 *
 * @author alan
 * @since 2024-05-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@NoArgsConstructor
public class SysPrintTemplateDeleteVo implements Serializable {

    @ApiModelProperty("打印模板id")
    @TableId
    @NotNull(message = "{NotNull.SysPrintTemplateDeleteVo.templateId}", groups = {UpdateGroup.class})
    private Long templateId;

    @ApiModelProperty("所属单据id")
    @NotNull(message = "{NotNull.SysPrintTemplateDeleteVo.billId}")
    private Long billId;
}
