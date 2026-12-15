package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.system.entity.SysPrintTemplate;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

/**
 * 打印模板详情页
 *
 * @author heyangyang
 * @since 2024-03-13
 */

@Getter
@Setter
@ToString(callSuper = true)
@NoArgsConstructor
public class SysPrintTemplateDetailVo extends SysPrintTemplate {

    @ApiModelProperty(value = "文件信息")
    private List<BizFileResp> files = new ArrayList<>();

}
