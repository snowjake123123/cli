package com.huake.erp.business.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2025-12-01
 */

@Getter
@Setter
@ApiModel("沟通联系人-建档公司信息")
public class ArchiveRelationArchiveInfoDto extends ArchiveRelationStatusDto implements Serializable {

    @ApiModelProperty("建档公司类型：58：客户，59：供货商，60：承运商，61：服务商")
    private Long companyType;

    @ApiModelProperty("建档公司名称")
    private String companyName;

    @ApiModelProperty("建档公司-主关联联系人职务")
    private String companyContactDuty;

}
