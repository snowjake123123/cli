package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Setter
@Getter
@ApiModel(value = "EdmUmailCustomerGroupRelationSaveReq", description = "联系人保存信息")
public class EdmUmailCustomerGroupRelationSaveReq implements Serializable {

    @Serial
    private static final long serialVersionUID = -956399399861476316L;

    @ApiModelProperty("邮箱地址")
    private String mail;
    
    @ApiModelProperty("姓名")
    private String name;
    
    @ApiModelProperty("性别")
    private String sex;
    
    @ApiModelProperty("职务")
    private String duty;
    
    @ApiModelProperty("国家")
    private String country;
}
