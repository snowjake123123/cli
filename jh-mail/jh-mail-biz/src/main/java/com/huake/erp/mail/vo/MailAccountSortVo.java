package com.huake.erp.mail.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 邮箱账号排序详情
 *
 * @author xiaokang
 * @since 2025-07-07
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "MailAccountSortVo", description = "邮箱账号排序详情")
public class MailAccountSortVo {

    @ApiModelProperty(value = "账号ID")
    private Long accountId;

    @ApiModelProperty(value = "排序号")
    private Integer sortOrder;

}
