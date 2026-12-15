package com.huake.erp.fms.service.declaration;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.fms.dao.FmsTaxRefundDeclarationBatchMapper;
import com.huake.erp.fms.dao.FmsTaxRefundDeclarationItemMapper;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationBatch;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationItem;
import com.huake.erp.fms.declaration.vo.req.DeclarationBatchDeleteReqVo;
import com.huake.erp.fms.declaration.vo.req.DeclarationBatchDetailReqVo;
import com.huake.erp.fms.declaration.vo.req.DeclarationBatchPageReqVo;
import com.huake.erp.fms.declaration.vo.req.DeclarationItemPageReqVo;
import com.huake.erp.fms.declaration.vo.resp.DeclarationBatchDetailRespVo;
import com.huake.erp.fms.declaration.vo.resp.DeclarationBatchRespVo;
import com.huake.erp.fms.declaration.vo.resp.DeclarationItemRespVo;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 财务退税申报批次查询服务。
 * 所有主键均在当前组织范围内校验，避免前端传入组织 ID 越权访问。
 *
 * @author sunxk
 * @since 2026-09-11
 */
@Service
public class FmsTaxRefundDeclarationService {

    @Resource
    private FmsTaxRefundDeclarationBatchMapper batchMapper;
    @Resource
    private FmsTaxRefundDeclarationItemMapper itemMapper;
    @Resource
    private FmsTaxRefundDeclarationRecalcService declarationRecalcService;
    @Resource
    private FmsTaxRefundFilingService filingService;
    @Resource
    private SysFileRelatedService fileRelatedService;

    public Page<DeclarationBatchRespVo> page(DeclarationBatchPageReqVo req) {
        normalizePageRequest(req);
        req.setOrgId(SecurityUtil.getUser().getOrgId());
        return batchMapper.findPage(req, new Page<>(safePage(req), safeSize(req)));
    }

    /**
     * 申报人动态漏斗，筛选条件与列表完全一致，keyword 作为漏斗框姓名过滤。
     */
    public Page<DownListVo> declarationNameFunnel(DeclarationBatchPageReqVo req) {
        normalizePageRequest(req);
        req.setOrgId(SecurityUtil.getUser().getOrgId());
        return batchMapper.declarationNameFunnel(req, new Page<>(safePage(req), safeSize(req)));
    }

    public DeclarationBatchDetailRespVo detail(DeclarationBatchDetailReqVo req) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        FmsTaxRefundDeclarationBatch batch = batchMapper.selectByIdAndOrg(orgId, req.getId());
        if (batch == null) {
            throw new ServiceException(FmsErrorCode.E74200);
        }
        DeclarationBatchDetailRespVo result = new DeclarationBatchDetailRespVo();
        result.setBatch(toBatchResp(batch));
        return result;
    }

    /**
     * 批量删除退税申报批次。
     *
     * <p>删除条件：到账状态为未到账（0）的批次才可删除。逐批次校验，均为整体拒绝、不做部分删除：
     * 任一批次不存在或已删除，按「退税申报批次不存在或无权限访问」（E74200）拒绝；
     * 任一批次为部分到账/全部到账，按「仅支持删除未到账的数据！」（E74208）拒绝。
     * 未到账即实际到账总额为0、无有效核销流水，因此无需回冲收款单已核销金额。</p>
     *
     * <p>同一事务内按序完成：
     * ① 明细删除前收集受影响电子报关单号：取批次下申报明细的出口货物报关单号
     *    （{@code sys_customs_no}，已去除末尾3位商品项号），必须先收集，明细删除后无从查询；
     * ② 申报明细按批次集合物理删除（明细表无 delete_flag，与导入整批替换同一删除口径）；
     * ③ 批次主表物理删除（批次号受 uk_tenant_org_batch_no 唯一约束，逻辑删除的行会阻塞
     *    同批次号重新导入），删除语句 WHERE 带
     *    arrival_status = 0 兜底：校验与删除之间若被核销并发改为已到账，则影响行数不足，
     *    整体回滚后重查并按实际状态区分 E74200/E74208，防止误删已到账批次；
     * ④ 按收集的报关单号联动重算电子报关单的申报状态、申报年月与申报批次号，判定口径与
     *    退税申报单导入回写完全一致（{@link FmsTaxRefundDeclarationRecalcService}，按
     *    报关单号和商品代码前8位聚合申报数量与报关商品明细数量比对，三态聚合为报关单级申报状态，
     *    批次归属按批次号升序取主批次）。删除后无剩余申报数量的报关单回落为未申报，
     *    并清空申报年月、申报批次号；申报批次关联行按重算结果整体重建；
     *    报关单在系统内不存在时无可回写对象，跳过关联。</p>
     *
     * <p>被删批次不参与重算：明细与批次均为物理删除，数量聚合无残留；
     * 状态重算查询 left join 批次表带 delete_flag = 0，带不出批次归属，
     * 主批次与关联行仅由剩余有效批次决定。</p>
     *
     * <p>不幂等：批次删除成功后重复提交同一请求，按批次不存在（E74200）拒绝。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(DeclarationBatchDeleteReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        List<Long> batchIds = req.getBatchIds().stream().distinct().collect(Collectors.toList());
        // 逐批次校验存在性与到账状态，任一批次不满足未到账即整体拒绝
        for (Long batchId : batchIds) {
            FmsTaxRefundDeclarationBatch batch = batchMapper.selectByIdAndOrg(orgId, batchId);
            if (batch == null) {
                throw new ServiceException(FmsErrorCode.E74200);
            }
            if (!Objects.equals(batch.getArrivalStatus(), 0)) {
                throw new ServiceException(FmsErrorCode.E74208);
            }
        }

        // 明细删除前先收集受影响的电子报关单号（去除商品项号）
        Set<String> affectedNos = new LinkedHashSet<>();
        for (Long batchId : batchIds) {
            for (FmsTaxRefundDeclarationItem item : itemMapper.selectByBatchId(orgId, batchId)) {
                if (CharSequenceUtil.isNotBlank(item.getSysCustomsNo())) {
                    affectedNos.add(item.getSysCustomsNo());
                }
            }
        }
        itemMapper.deleteByBatchIds(orgId, batchIds);

        // 影响行数不足说明并发下部分批次已删除或到账状态已变化，整体回滚并按实际状态提示
        if (batchMapper.deleteUnarrivedByIds(orgId, batchIds) != batchIds.size()) {
            for (Long batchId : batchIds) {
                if (batchMapper.selectByIdAndOrg(orgId, batchId) == null) {
                    throw new ServiceException(FmsErrorCode.E74200);
                }
            }
            throw new ServiceException(FmsErrorCode.E74208);
        }
        fileRelatedService.deleteFileRelatedByObjIdsAndObjType(
                batchIds, FileObjTypeEnum.TAX_REFUND_DECLARATION_IMPORT_FILE.getObjType());
        declarationRecalcService.recalcBySysCustomsNos(orgId, user, affectedNos);
        // 备案库删源联动（同事务）
        filingService.refreshRegistrationAfterSourceDeleted(affectedNos, orgId);
        return BaseResult.ofSuccess();
    }

    /**
     * 报关明细分页查询，对应申报明细抽屉报关明细页签的筛选与分页。
     */
    public Page<DeclarationItemRespVo> itemPage(DeclarationItemPageReqVo req) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (batchMapper.selectByIdAndOrg(orgId, req.getBatchId()) == null) {
            throw new ServiceException(FmsErrorCode.E74200);
        }
        req.setOrgId(orgId);
        return itemMapper.findItemPage(req, new Page<>(safePage(req), safeSize(req)));
    }

    private DeclarationBatchRespVo toBatchResp(FmsTaxRefundDeclarationBatch batch) {
        DeclarationBatchRespVo resp = new DeclarationBatchRespVo();
        resp.setId(batch.getId());
        resp.setBatchNo(batch.getBatchNo());
        resp.setTaxPeriod(batch.getTaxPeriod());
        resp.setBatchSeq(batch.getBatchSeq());
        resp.setDeclarationName(batch.getDeclarationName());
        resp.setDeclarationDate(batch.getDeclarationDate());
        resp.setCurrency(batch.getCurrency());
        resp.setEstimatedRefundAmount(batch.getEstimatedRefundAmount());
        resp.setActualReceivedAmount(batch.getActualReceivedAmount());
        resp.setArrivalStatus(batch.getArrivalStatus());
        resp.setCreateBy(batch.getCreateBy());
        resp.setCreateTime(batch.getCreateTime());
        resp.setUpdateTime(batch.getUpdateTime());
        return resp;
    }

    private void normalizePageRequest(DeclarationBatchPageReqVo req) {
        if (req.getDateType() == null) {
            req.setDateType(0);
        }
    }

    private long safePage(PageVO req) {
        return req.getPageNum() == null || req.getPageNum() < 1 ? 1 : req.getPageNum();
    }

    private long safeSize(PageVO req) {
        return req.getPageSize() == null ? 20 : Math.min(Math.max(req.getPageSize(), 1), 100);
    }
}
