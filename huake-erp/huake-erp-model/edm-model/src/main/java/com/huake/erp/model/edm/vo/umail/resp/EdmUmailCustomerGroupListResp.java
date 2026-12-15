package com.huake.erp.model.edm.vo.umail.resp;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 营销客群列表响应
 *
 * @author lwk
 * @date 2026/04/09
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCustomerGroupListResp", description = "营销客群列表响应")
public class EdmUmailCustomerGroupListResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -4975585513100186260L;

    @ApiModelProperty("分页结果")
    private Page<EdmUmailCustomerGroupPageResp> page;

    @ApiModelProperty("统计更新时间")
    private String statRefreshTime;
}
