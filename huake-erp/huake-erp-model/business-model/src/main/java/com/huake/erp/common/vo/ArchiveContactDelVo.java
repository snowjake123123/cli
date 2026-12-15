package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 联系人删除
 *
 * @author heyangyang
 * @since 2025-11-25
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ArchiveContactDelVo implements Serializable {

    @ApiModelProperty("要删除的主键id")
    private List<Long> archiveContactIdList;

}
