package com.huake.erp.model.edm.vo.resp;

import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2024-07-05
 */
@Getter
@Setter
public class EdmOuterCustomerPageResp implements Serializable {

    @ApiModelProperty(value = "客户ID")
    @TableId
    private Long id;

    @ApiModelProperty(value = "客群ID")
    private Long groupId;

    @ApiModelProperty(value = "客户名称")
    private String name;

    @ApiModelProperty(value = "联系人名称")
    private String contactName;

    @ApiModelProperty(value = "联系邮箱")
    private String email;

    @ApiModelProperty(value = "国家id")
    private Long countryId;

    @ApiModelProperty(value = "国家")
    private String countryName;

    @ApiModelProperty(value = "联系电话")
    private String phone;

    @ApiModelProperty(value = "公司网址")
    private String website;

    @ApiModelProperty(value = "备注")
    private String remarks;

    @ApiModelProperty(value = "组织id")
    private Long orgId;
}
