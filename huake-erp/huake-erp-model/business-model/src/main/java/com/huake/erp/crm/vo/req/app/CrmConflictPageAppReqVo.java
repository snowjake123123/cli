package com.huake.erp.crm.vo.req.app;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 移动端分页冲突查询
 *
 * @author heyangyang
 * @since 2024-02-01
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmConflictPageAppReqVo", description = "移动端客户冲突查询")
public class CrmConflictPageAppReqVo extends PageVO implements Serializable {

}
