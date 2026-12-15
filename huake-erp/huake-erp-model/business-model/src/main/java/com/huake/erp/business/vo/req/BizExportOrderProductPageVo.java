package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 出口订单产品分页查询
 *
 * @author heyangyang
 * @since 2023-03-24
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizExportOrderProductPageVo", description = "出口订单产品信息")
public class BizExportOrderProductPageVo extends PageVO implements Serializable {

    private Long exportOdId;

}
