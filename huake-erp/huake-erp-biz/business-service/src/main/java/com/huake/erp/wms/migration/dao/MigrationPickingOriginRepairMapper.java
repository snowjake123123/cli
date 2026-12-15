package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 按原拣配单独立核实业务、执行单及BD冻结入库链，不复用错误迁移分摊。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationPickingOriginRepairMapper {
    /**
     * 批量保留本页原单的全部历史绑定候选，缺失、多条均交给WMS阻塞判断。
     *
     * @param request 固化租户组织范围
     * @param ids     WMS本页提供的原拣配单ID
     * @return 原单SKU行及BD、FRZ、IBD事实
     */
    List<Map<String, Object>> origins(@Param("q") InventoryRepairBatchReqDto request, @Param("ids") List<Long> ids);

    /**
     * 核实电商SKU行与产品行的唯一原单映射，供历史拣货跨行锚证明使用。
     *
     * @param request 认证租户组织范围
     * @param ids 本页原正拣业务SKU行
     * @return 保留重复候选的产品、SKU及出库行身份
     */
    List<Map<String, Object>> ecommerceLines(@Param("q") InventoryRepairBatchReqDto request, @Param("ids") List<Long> ids);
    /**
     * 原拣配SKU对应的全部出库头和OBD原像，删除头没有子行时仍保留。
     *
     * @param request 固化认证租户组织
     * @param scope WMS当前页完整组的五种事实身份及原单SKU
     * @return 保留多值与缺失证据的原单、出库、绑定链
     */
    List<Map<String, Object>> outboundOrigins(@Param("q") InventoryRepairBatchReqDto request,
                                               @Param("scope") List<Map<String, Object>> scope);

    /**
     * 批量读取成本账与Saga对五种原事实身份的真实引用候选。
     *
     * @param request 固化认证租户组织
     * @param scope WMS本页流水、正拣、请求与操作身份
     * @return 标量精确引用及须逐叶确认的JSON候选
     */
    List<Map<String, Object>> archiveReferences(@Param("q") InventoryRepairBatchReqDto request,
                                                @Param("scope") List<Map<String, Object>> scope);
}
