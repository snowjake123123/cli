package com.huake.erp.fms.service.declaration;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsOtherReceiptMapper;
import com.huake.erp.fms.dao.FmsTaxRefundDeclarationBatchMapper;
import com.huake.erp.fms.dao.FmsTaxRefundWriteOffMapper;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationBatch;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundWriteOff;
import com.huake.erp.fms.declaration.vo.req.ArrivalDetailReqVo;
import com.huake.erp.fms.declaration.vo.req.WriteOffDeleteReqVo;
import com.huake.erp.fms.declaration.vo.req.WriteOffReceiptPageReqVo;
import com.huake.erp.fms.declaration.vo.req.WriteOffSaveItemVo;
import com.huake.erp.fms.declaration.vo.req.WriteOffSaveReqVo;
import com.huake.erp.fms.declaration.vo.resp.ArrivalDetailRespVo;
import com.huake.erp.fms.declaration.vo.resp.WriteOffReceiptCandidateRespVo;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 财务退税-关联收款单服务：候选收款单查询、核销流水保存与到账状态维护。
 * 核销流水不可变，只增不改不删；到账状态按"实际到账总额与预计退税总额相差不超过0.01"口径判定。
 *
 * @author sunxk
 * @since 2026-09-11
 */
@Service
public class FmsTaxRefundWriteOffService {

    @Resource
    private FmsOtherReceiptMapper otherReceiptMapper;
    @Resource
    private FmsTaxRefundDeclarationBatchMapper batchMapper;
    @Resource
    private FmsTaxRefundWriteOffMapper writeOffMapper;

    /**
     * 关联收款单弹框候选收款单列表（全量）：当前组织、单据已完成、剩余可核销金额大于0。
     */
    public List<WriteOffReceiptCandidateRespVo> receiptList(WriteOffReceiptPageReqVo req) {
        req.setOrgId(SecurityUtil.getUser().getOrgId());
        return otherReceiptMapper.findWriteOffCandidates(req);
    }

    /**
     * 收款人动态漏斗，筛选条件与弹框分页完全一致，keyword 作为漏斗框姓名过滤。
     */
    public Page<DownListVo> receiptorFunnel(WriteOffReceiptPageReqVo req) {
        req.setOrgId(SecurityUtil.getUser().getOrgId());
        return otherReceiptMapper.findReceiptorFunnel(new Page<>(safePage(req), safeSize(req)), req);
    }

    /**
     * 确定核销：校验通过后写不可变核销流水，累加收款单已核销金额与批次实际到账总额，并重判到账状态。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> saveWriteOff(WriteOffSaveReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        FmsTaxRefundDeclarationBatch batch = batchMapper.selectByIdAndOrg(orgId, req.getBatchId());
        if (batch == null) {
            throw new ServiceException(FmsErrorCode.E74200);
        }
        List<WriteOffSaveItemVo> items = req.getItems();
        if (CollUtil.isEmpty(items)) {
            throw new ServiceException(FmsErrorCode.E74204);
        }
        // 同一收款单多行输入合并为一行核销
        Map<Long, BigDecimal> amountByReceipt = new LinkedHashMap<>();
        for (WriteOffSaveItemVo item : items) {
            if (item.getReceiptId() == null || item.getWriteOffAmount() == null
                    || item.getWriteOffAmount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ServiceException(FmsErrorCode.E74203);
            }
            amountByReceipt.merge(item.getReceiptId(), item.getWriteOffAmount(), BigDecimal::add);
        }
        BigDecimal total = amountByReceipt.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        // 幂等：同一请求号只处理一次
        if (CharSequenceUtil.isNotBlank(req.getSourceRequestNo())
                && writeOffMapper.selectCount(new LambdaQueryWrapper<FmsTaxRefundWriteOff>()
                .eq(FmsTaxRefundWriteOff::getOrgId, orgId)
                .eq(FmsTaxRefundWriteOff::getSourceRequestNo, req.getSourceRequestNo().trim())) > 0) {
            return BaseResult.ofSuccess();
        }
        // 校验收款单当前仍可核销（已完成且剩余可核销金额充足）
        List<WriteOffReceiptCandidateRespVo> candidates =
                otherReceiptMapper.selectWriteOffCandidateByIds(orgId, new ArrayList<>(amountByReceipt.keySet()));
        Map<Long, WriteOffReceiptCandidateRespVo> candidateMap = candidates.stream()
                .collect(Collectors.toMap(WriteOffReceiptCandidateRespVo::getId, Function.identity()));
        for (Map.Entry<Long, BigDecimal> entry : amountByReceipt.entrySet()) {
            WriteOffReceiptCandidateRespVo candidate = candidateMap.get(entry.getKey());
            if (candidate == null) {
                throw new ServiceException(FmsErrorCode.E74205);
            }
            if (entry.getValue().compareTo(candidate.getWriteOffableAmount()) > 0) {
                throw new ServiceException(FmsErrorCode.E74202, candidate.getCode());
            }
        }
        // 写不可变核销流水并累加收款单已核销金额，更新0行说明并发下剩余可核销金额不足
        Date now = new Date();
        for (Map.Entry<Long, BigDecimal> entry : amountByReceipt.entrySet()) {
            WriteOffReceiptCandidateRespVo candidate = candidateMap.get(entry.getKey());
            FmsTaxRefundWriteOff writeOff = new FmsTaxRefundWriteOff();
            writeOff.setId(IdWorker.getId());
            writeOff.setOrgId(orgId);
            writeOff.setBatchId(batch.getId());
            writeOff.setBatchNo(batch.getBatchNo());
            writeOff.setReceiptId(entry.getKey());
            writeOff.setReceiptNo(candidate.getCode());
            writeOff.setWriteOffAmount(entry.getValue());
            writeOff.setWriteOffTime(now);
            writeOff.setWriteOffBy(user.getUserId());
            if (CharSequenceUtil.isNotBlank(req.getSourceRequestNo())) {
                writeOff.setSourceRequestNo(req.getSourceRequestNo().trim());
            }
            if (otherReceiptMapper.increaseWrittenOffAmount(orgId, entry.getKey(), entry.getValue()) == 0) {
                throw new ServiceException(FmsErrorCode.E74202, candidate.getCode());
            }
            writeOffMapper.insert(writeOff);
        }
        // 批次实际到账总额累加并按容差0.01重判到账状态；更新0行说明批次已被并发删除，整体回滚
        if (batchMapper.increaseActualReceived(orgId, batch.getId(), total) == 0) {
            throw new ServiceException(FmsErrorCode.E74200);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 批量删除核销流水：删除范围限定在同一个申报批次内，删除后该次核销不再计入到账。
     *
     * <p>同一事务内完成：核销流水逻辑删除保留审计 → 反向冲减收款单已核销金额 →
     * 按核销流水ID清理收款单侧抵扣流水 → 冲减批次实际到账总额并重判到账状态。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deleteWriteOff(WriteOffDeleteReqVo req) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (batchMapper.selectByIdAndOrg(orgId, req.getBatchId()) == null) {
            throw new ServiceException(FmsErrorCode.E74200);
        }
        List<Long> writeOffIds = req.getIds().stream().distinct().collect(Collectors.toList());
        List<FmsTaxRefundWriteOff> writeOffs = writeOffMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundWriteOff>()
                .eq(FmsTaxRefundWriteOff::getOrgId, orgId)
                .eq(FmsTaxRefundWriteOff::getBatchId, req.getBatchId())
                .in(FmsTaxRefundWriteOff::getId, writeOffIds));
        // 全部已被删除时按幂等处理直接返回，避免重复提交报错
        if (writeOffs.isEmpty()) {
            return BaseResult.ofSuccess();
        }
        // 存在不属于该申报单或已删除的流水时整体拒绝，避免误删其它申报单的核销记录
        if (writeOffs.size() != writeOffIds.size()) {
            throw new ServiceException(FmsErrorCode.E74206);
        }
        // 同一收款单可能被多次核销，按收款单汇总后一次性回退已核销金额
        Map<Long, BigDecimal> amountByReceipt = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (FmsTaxRefundWriteOff writeOff : writeOffs) {
            amountByReceipt.merge(writeOff.getReceiptId(), writeOff.getWriteOffAmount(), BigDecimal::add);
            total = total.add(writeOff.getWriteOffAmount());
        }
        // 逻辑删除核销流水，审计痕迹保留，到账明细查询过滤 delete_flag 后不再展示；
        // 并发重复删除时影响行数不足，直接返回，避免重复冲减收款单和批次金额。
        if (writeOffMapper.deleteByIds(writeOffIds) < writeOffIds.size()) {
            return BaseResult.ofSuccess();
        }
        for (Map.Entry<Long, BigDecimal> entry : amountByReceipt.entrySet()) {
            otherReceiptMapper.decreaseWrittenOffAmount(orgId, entry.getKey(), entry.getValue());
        }
        batchMapper.decreaseActualReceived(orgId, req.getBatchId(), total);
        return BaseResult.ofSuccess();
    }

    /**
     * 到账明细页签分页：批次下核销流水，确认到账金额即核销金额。
     */
    public Page<ArrivalDetailRespVo> arrivalPage(ArrivalDetailReqVo req) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (batchMapper.selectByIdAndOrg(orgId, req.getBatchId()) == null) {
            throw new ServiceException(FmsErrorCode.E74200);
        }
        req.setOrgId(orgId);
        return writeOffMapper.findArrivalPage(new Page<>(safePage(req), safeSize(req)), req);
    }

    private long safePage(PageVO req) {
        return req.getPageNum() == null || req.getPageNum() < 1 ? 1 : req.getPageNum();
    }

    private long safeSize(PageVO req) {
        return req.getPageSize() == null ? 20 : Math.min(Math.max(req.getPageSize(), 1), 100);
    }
}
