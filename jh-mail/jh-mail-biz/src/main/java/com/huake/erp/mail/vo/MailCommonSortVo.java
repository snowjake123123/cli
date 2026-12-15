package com.huake.erp.mail.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 邮箱通用排序
 *
 * @author xiaokang
 * @since 2026-02-06
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "MailCommonSortVo", description = "邮箱通用排序")
public class MailCommonSortVo {

    @ApiModelProperty(value = "ID")
    private Long id;

    @ApiModelProperty(value = "排序号")
    private Integer sortOrder;

}
