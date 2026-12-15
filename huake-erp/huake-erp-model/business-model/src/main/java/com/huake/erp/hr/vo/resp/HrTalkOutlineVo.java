package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈模板提纲项（逐项卡片：提纲单行 + 说明多行，GGXM-2771 重构 B9）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkOutlineVo", description = "面谈模板提纲项")
public class HrTalkOutlineVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "提纲不能为空")
    @Size(max = 100, message = "提纲长度不能超过100")
    @ApiModelProperty("提纲(必填,限长100)")
    private String title;

    @Size(max = 300, message = "说明长度不能超过300")
    @ApiModelProperty("说明(选填,限长300)")
    private String description;
}
