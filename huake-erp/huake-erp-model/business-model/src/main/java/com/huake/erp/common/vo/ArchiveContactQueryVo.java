package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 联系联系档案信息查询
 *
 * @author heyangyang
 * @since 2025-11-27
 */

@Getter
@Setter
@NoArgsConstructor
public class ArchiveContactQueryVo implements Serializable {

    @ApiModelProperty("单据id")
    private List<Long> moduleIdList;

    @ApiModelProperty("单据类型")
    private String moduleName;

    @ApiModelProperty("联系人类型")
    private String contactTypeName;

    @ApiModelProperty("联系人id")
    private Long contactId;

    public ArchiveContactQueryVo(List<Long> moduleIdList, String moduleName, String contactTypeName) {
        this.moduleIdList = moduleIdList;
        this.moduleName = moduleName;
        this.contactTypeName = contactTypeName;
    }

    public ArchiveContactQueryVo(Long contactId, String contactTypeName) {
        this.contactId = contactId;
        this.contactTypeName = contactTypeName;
    }
}
