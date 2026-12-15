package com.huake.erp.fms.service.customs;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclarationBatchRel;
import com.huake.erp.fms.customs.vo.resp.CustomsRelatedDocumentRespVo;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsDeclarationBatchRelMapper;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 电子报关单退税申报批次关联服务。
 * <p>关联行是本模块的派生投影，唯一写入方为退税申报单导入：
 * 每次重算后按报关单整体重建（物理删除 + 批量插入），保证关联行集合与申报明细现状一致。</p>
 *
 * @author sunxk
 * @since 2026-09-16
 */
@Slf4j
@Service
public class FmsTaxRefundCustomsDeclarationBatchService {

    /**
     * 关联行多值批量插入的分片大小，避免单条 SQL 过长。
     */
    private static final int INSERT_BATCH_SIZE = 500;

    @Resource
    private FmsTaxRefundCustomsDeclarationBatchRelMapper batchRelMapper;

    /**
     * 按报关单整体重建申报批次关联：先物理删除入参报关单的全部关联行，再批量插入入参关联行。
     * <p>本次导入涉及的全部报关单一次处理，删除与插入各只发批量语句，避免按报关单循环写库。
     * 关联行集合中不含某报关单时，即表示该报关单的关联需要清空。</p>
     *
     * @param user           当前登录用户，提供租户与审计字段
     * @param declarationIds 本次需要重建关联的报关单主表ID集合
     * @param relations      全部待写入的关联行，调用方须已填充 customsDeclarationId/batchId/batchNo/taxPeriod
     */
    public void replaceByDeclarations(SecurityUserInfo user, List<Long> declarationIds,
                                     List<FmsTaxRefundCustomsDeclarationBatchRel> relations) {
        if (CollUtil.isEmpty(declarationIds)) {
            return;
        }
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        batchRelMapper.deleteByDeclarationIds(orgId, declarationIds);
        if (CollUtil.isEmpty(relations)) {
            return;
        }
        Date now = new Date();
        for (FmsTaxRefundCustomsDeclarationBatchRel relation : relations) {
            relation.setId(IdWorker.getId());
            relation.setTenantId(tenantId);
            relation.setOrgId(orgId);
            relation.setDeleteFlag(0);
            relation.setCreateBy(user.getUserId());
            relation.setCreateTime(now);
            relation.setUpdateBy(user.getUserId());
            relation.setUpdateTime(now);
        }
        for (int start = 0; start < relations.size(); start += INSERT_BATCH_SIZE) {
            batchRelMapper.insertBatch(relations.subList(start, Math.min(start + INSERT_BATCH_SIZE, relations.size())));
        }
    }

    /**
     * 按报关单ID批量查询申报批次关联视图。
     *
     * @param orgId          组织ID
     * @param declarationIds 报关单主表ID集合
     * @return 关联视图集合，入参为空时返回空集合
     */
    public List<CustomsRelatedDocumentRespVo> listByDeclarationIds(Long orgId, List<Long> declarationIds) {
        if (CollUtil.isEmpty(declarationIds)) {
            return List.of();
        }
        return batchRelMapper.selectByDeclarationIds(orgId, declarationIds);
    }

    /**
     * 按报关单ID物理清理申报批次关联，供电子报关单导入批次删除时兜底。
     *
     * @param orgId          组织ID
     * @param declarationIds 报关单主表ID集合
     */
    public void physicalDeleteByDeclarationIds(Long orgId, List<Long> declarationIds) {
        if (CollUtil.isNotEmpty(declarationIds)) {
            batchRelMapper.deleteByDeclarationIds(orgId, declarationIds);
        }
    }
}
