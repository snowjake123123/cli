package com.huake.erp.chat.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2025-11-26
 */
@Getter
@Setter
@ApiModel("主关联档案 联系人分页查询入参")
@ToString
@EqualsAndHashCode(callSuper = true)
public class AssociatedContactReqVo extends PageVO implements Serializable {

    @ApiModelProperty("主关联档案主键id")
    private Long primaryArchiveId;

    @ApiModelProperty("沟通联系人id")
    private Long chatContactId;
}
