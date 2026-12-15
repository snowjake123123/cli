package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Collection;

/**
 * 查询档案的服务类，根据联系人的某些信息
 *
 * @author heyangyang
 * @since 2025-11-24
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ArchiveCommonQueryVo implements Serializable {

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("联系方式编码")
    private String contactTypeCode;

    @ApiModelProperty("值信息")
    private Collection<String> valueList;


}
