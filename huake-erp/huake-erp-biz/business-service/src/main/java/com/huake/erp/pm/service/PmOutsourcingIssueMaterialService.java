package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingIssueMaterialMapper;
import com.huake.erp.pm.entity.PmOutsourcingIssueMaterial;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssueMaterialRespVo;
import com.huake.erp.wms.service.inv.WmsInvCommonService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 委外发料单-物料信息 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-20
 */
@Service
public class PmOutsourcingIssueMaterialService extends ServiceImpl<PmOutsourcingIssueMaterialMapper, PmOutsourcingIssueMaterial> {

    @Resource
    private WmsInvCommonService wmsInvCommonService;

    /**
     * 批量插入
     *
     * @param issueId          委外发料单ID
     * @param issueProductList 委外发料单-物料信息
     */
    public void insertBatch(Long issueId, List<PmOutsourcingIssueMaterial> issueProductList) {
        if (CollUtil.isEmpty(issueProductList)) {
            return;
        }
        for (PmOutsourcingIssueMaterial issueProduct : issueProductList) {
            issueProduct.setIssueId(issueId);
        }
        baseMapper.insertBatchSomeColumn(issueProductList);
    }

    /**
     * 根据委外发料单ID查询委外发料单-物料信息
     *
     * @param issueId 委外发料单ID
     * @return 委外发料单-物料信息
     */
    public List<PmOutsourcingIssueMaterialRespVo> listMaterialByIssueId(Long issueId) {
        List<PmOutsourcingIssueMaterialRespVo> result = baseMapper.listMaterialByIssueId(issueId);
        // 设置可用库存
        wmsInvCommonService.setAvailableStock(result, PmOutsourcingIssueMaterialRespVo::getSkuPdId,
                PmOutsourcingIssueMaterialRespVo::setAvailableStock);
        return result;
    }

    /**
     * 根据委外发料单ID查询带产品快照信息的物料行。
     *
     * <p>实体中的 pdId、skuPdId 是 {@code @TableField(exist = false)} 的快照关联字段，
     * MyBatis-Plus 原生 list 查询不会回填（恒为 null），必须走快照表 join 的本查询；
     * 与 {@link #listMaterialByIssueId(Long)} 的区别是本方法不额外远程填充可用库存，
     * 供拣配提交、出库确认等事务内校验链路使用。</p>
     *
     * @param issueId 委外发料单ID
     * @return 带 pdId、skuPdId 等快照字段的委外发料单-物料信息
     */
    public List<PmOutsourcingIssueMaterialRespVo> listSnapshotMaterialByIssueId(Long issueId) {
        return baseMapper.listMaterialByIssueId(issueId);
    }

    /**
     * 批量更新
     *
     * @param issueId          委外发料单ID
     * @param issueProductList 委外发料单-物料信息
     */
    public void updateBatch(Long issueId, List<PmOutsourcingIssueMaterial> issueProductList) {
        // 删除旧数据
        deleteBatch(Collections.singletonList(issueId));

        // 插入新数据
        insertBatch(issueId, issueProductList);
    }

    /**
     * 批量删除
     *
     * @param issueIdList 委外发料单ID列表
     */
    private void deleteBatch(List<Long> issueIdList) {
        if (CollUtil.isEmpty(issueIdList)) {
            return;
        }
        LambdaQueryWrapper<PmOutsourcingIssueMaterial> queryWrapper = new LambdaQueryWrapper<PmOutsourcingIssueMaterial>()
                .in(PmOutsourcingIssueMaterial::getIssueId, issueIdList);
        remove(queryWrapper);
    }

    /**
     * 查询委外发料单-物料信息
     *
     * @param orderId 委外订单ID
     * @return 委外发料单-物料信息
     */
    public Map<Long, BigDecimal> materialIssueMaterialQuantity(Long orderId) {
        List<PmOutsourcingIssueMaterial> pmOutsourcingIssueMaterials = baseMapper.materialIssueMaterialQuantity(orderId);
        return pmOutsourcingIssueMaterials.stream().collect(Collectors.toMap(PmOutsourcingIssueMaterial::getOutsourcingMaterialId, PmOutsourcingIssueMaterial::getIssueMaterialQuantity));
    }
}
