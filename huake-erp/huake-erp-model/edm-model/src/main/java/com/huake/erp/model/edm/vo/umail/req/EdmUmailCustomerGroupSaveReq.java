package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.util.List;

/**
 * 客群保存请求
 *
 * @author lwk
 * @since 2026-03-20
 */
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "EdmUmailCustomerGroupSaveReq", description = "客群保存请求")
public class EdmUmailCustomerGroupSaveReq extends EdmUmailCampaignRecipientSaveVo {

    @Serial
    private static final long serialVersionUID = 3040114548166386310L;

    @ApiModelProperty("客群ID（更新时必填）")
    private Long id;

    @NotBlank(message = "客群名称不能为空")
    @ApiModelProperty(value = "客群名称", required = true)
    private String name;

    @ApiModelProperty("类型：1静态 2动态")
    private Integer type;

    @ApiModelProperty("描述")
    private String description;

    @ApiModelProperty("动态客群筛选条件（JSON格式）")
    private String filter;

    @ApiModelProperty("共享用户ID列表")
    private List<Long> shareUserIds;
}
