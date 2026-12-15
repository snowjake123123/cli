package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.system.entity.SysPrintTemplate;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * 打印模板返回数据调整
 *
 * @author heyangyang
 * @since 2024-03-13
 */
@Setter
@Getter
@ToString(callSuper = true)
@NoArgsConstructor
public class SysPrintTemplatePageRespVo extends SysPrintTemplate {

    @ApiModelProperty("文件地址")
    private String filePath;
    private String fileName;

    @ApiModelProperty(value = "是否系统内置")
    private Boolean isSystem;

}
