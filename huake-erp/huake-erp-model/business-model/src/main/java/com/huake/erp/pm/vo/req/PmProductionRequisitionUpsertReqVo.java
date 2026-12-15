package com.huake.erp.pm.vo.req;

import com.huake.erp.pm.entity.PmProductionRequisition;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 新增生产领料单信息
 *
 * @author heyangyang
 * @since 2025-07-22
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class PmProductionRequisitionUpsertReqVo extends PmProductionRequisition implements Serializable {



}
