package com.huake.erp.common.vo;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 客户联系人列表查询
 *
 * @author heyangyang
 * @since 2025-12-03
 */

@Getter
@Setter
public class ArchiveActiveContactVo extends PageVO implements Serializable {

    @ApiModelProperty("聊天平台联系人唯一主键")
    private Long chatContactId;

    @ApiModelProperty("聊天档案id")
    private Long billId;

    @ApiModelProperty("档案类型")
    private Integer billType;

    @ApiModelProperty(value = "模块名称", hidden = true)
    private String moduleName;

    @ApiModelProperty(value = "联系人排序id集合", hidden = true)
    private List<Long> contactIdSort;

}
