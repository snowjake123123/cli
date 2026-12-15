package com.huake.erp.fms.service.customs;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclaration;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsItem;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsSalesOrderRel;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsStatusLog;
import com.huake.erp.fms.customs.enums.CustomsMatchStatusEnum;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsDeclarationMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsItemMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsMatchDetailMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsStatusLogMapper;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StopWatch;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 每张电子报关单的独立事务处理服务。
 *
 * @author sunxk
 * @since 2026-09-07
 */
@Slf4j
@Service
public class FmsTaxRefundCustomsRecordService {
    @Resource
    private FmsTaxRefundCustomsDeclarationMapper declarationMapper;
    @Resource
    private FmsTaxRefundCustomsItemMapper itemMapper;
    @Resource
    private FmsTaxRefundCustomsStatusLogMapper statusLogMapper;
    @Resource
    private FmsTaxRefundCustomsMatchService matchService;
    @Resource
    private FmsTaxRefundCustomsMatchDetailMapper matchDetailMapper;
    @Resource
    private FmsTaxRefundCustomsRelatedDocumentService relatedDocumentService;
    @Resource
    private FmsTaxRefundCustomsSalesOrderRelService salesOrderRelService;

    /**
     * 保存一张解析完成且未重复的报关单，并在同一事务中执行自动匹配。
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public FmsTaxRefundCustomsSaveResult saveOne(CustomsXmlDocument source, SysFile file, Long taskId,
                                                SecurityUserInfo user, String requestNo) {
        StopWatch stopWatch = new StopWatch();
        Long connectionId = null;
        try {
            startStage(stopWatch, "QUERY_CONNECTION", taskId, source.getCustomsNo(), connectionId);
            connectionId = declarationMapper.selectConnectionId();
            log.info("电子报关单事务开始，taskId={}, requestNo={}, tenantId={}, orgId={}, customsNo={}, fileId={}, itemCount={}, connectionId={}",
                    taskId, requestNo, user.getTenantId(), user.getOrgId(), source.getCustomsNo(),
                    file.getFileId(), source.getItems().size(), connectionId);
            startStage(stopWatch, "CHECK_DUPLICATE", taskId, source.getCustomsNo(), connectionId);
            if (declarationMapper.selectByCustomsNo(user.getOrgId(), source.getCustomsNo()) != null) {
                return null;
            }
            startStage(stopWatch, "SAVE_DECLARATION", taskId, source.getCustomsNo(), connectionId);
            FmsTaxRefundCustomsDeclaration declaration = new FmsTaxRefundCustomsDeclaration();
            declaration.setId(IdWorker.getId());
            declaration.setTenantId(user.getTenantId());
            declaration.setOrgId(user.getOrgId());
            declaration.setCustomsNo(source.getCustomsNo());
            declaration.setExportDate(source.getExportDate());
            declaration.setContractNo(source.getContractNo());
            declaration.setTradeType(source.getTradeType());
            declaration.setTradeMode(source.getTradeMode());
            declaration.setTransportName(source.getTransportName());
            declaration.setInspectionNo(source.getInspectionNo());
            declaration.setVerificationNo(source.getVerificationNo());
            declaration.setFreightAmount(source.getFreight().getAmount());
            declaration.setFreightType(source.getFreight().getType());
            declaration.setFreightCurrency(source.getFreight().getCurrency());
            declaration.setInsuranceAmount(source.getInsurance().getAmount());
            declaration.setInsuranceType(source.getInsurance().getType());
            declaration.setInsuranceCurrency(source.getInsurance().getCurrency());
            declaration.setOtherFeeAmount(source.getOtherFee().getAmount());
            declaration.setOtherFeeType(source.getOtherFee().getType());
            declaration.setOtherFeeCurrency(source.getOtherFee().getCurrency());
            declaration.setGoodsAmount(source.getItems().stream().map(CustomsXmlDocument.Item::getAmount)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(7, RoundingMode.HALF_UP));
            declaration.setMatchStatus(CustomsMatchStatusEnum.UNMATCHED.getValue());
            declaration.setEstimatedRefundAmount(BigDecimal.ZERO);
            declaration.setImportTaskId(taskId);
            declaration.setSourceFileId(file.getFileId());
            declaration.setSourceFileName(file.getFileRealName());
            declaration.setSourceFileHash(file.getMd5Code());
            declaration.setVersion(0);
            declarationMapper.insert(declaration);

            startStage(stopWatch, "SAVE_ITEMS", taskId, source.getCustomsNo(), connectionId);
            List<FmsTaxRefundCustomsItem> items = new ArrayList<>();
            for (CustomsXmlDocument.Item sourceItem : source.getItems()) {
                FmsTaxRefundCustomsItem item = new FmsTaxRefundCustomsItem();
                item.setId(IdWorker.getId());
                item.setTenantId(user.getTenantId());
                item.setOrgId(user.getOrgId());
                item.setCustomsDeclarationId(declaration.getId());
                item.setItemNo(sourceItem.getItemNo());
                item.setHsCode(sourceItem.getHsCode());
                item.setProductName(sourceItem.getProductName());
                item.setCurrency(sourceItem.getCurrency());
                item.setAmount(sourceItem.getAmount());
                item.setDeclaredQuantity(sourceItem.getDeclaredQuantity());
                item.setDeclaredUnit(sourceItem.getDeclaredUnit());
                item.setFirstQuantity(sourceItem.getFirstQuantity());
                item.setFirstUnit(sourceItem.getFirstUnit());
                item.setSecondQuantity(sourceItem.getSecondQuantity());
                item.setSecondUnit(sourceItem.getSecondUnit());
                item.setUnitPrice(sourceItem.getAmount() == null || sourceItem.getDeclaredQuantity() == null || sourceItem.getDeclaredQuantity().compareTo(BigDecimal.ZERO) == 0
                        ? null : AmountUtil.divideSevenPlaces(sourceItem.getAmount(), sourceItem.getDeclaredQuantity()));
                item.setVersion(0);
                items.add(item);
            }
            itemMapper.insert(items);
            startStage(stopWatch, "REPLACE_SALES_ORDER_RELATIONS", taskId, source.getCustomsNo(), connectionId);
            // 销售订单关系是客户/制单人/系统报关单证展示的权威来源，不依赖下游发票候选是否存在。
            List<FmsTaxRefundCustomsSalesOrderRel> salesOrders =
                    salesOrderRelService.matchAutomatically(declaration, List.of(), user);
            startStage(stopWatch, "REPLACE_RELATED_DOCUMENTS", taskId, source.getCustomsNo(), connectionId);
            // 单据级关联独立于商品匹配维护，商品全部未匹配时仍保留系统报关单证和发票关联。
            List<Long> orderIds = salesOrders.stream().map(FmsTaxRefundCustomsSalesOrderRel::getSalesOrderId)
                    .filter(Objects::nonNull).collect(Collectors.toList());
            relatedDocumentService.replaceBySalesOrderIds(declaration, orderIds, user);
            startStage(stopWatch, "AUTO_MATCH", taskId, source.getCustomsNo(), connectionId);
            int status = matchService.refresh(declaration, items, salesOrders, Set.of(), true, user);
            declarationMapper.updateMatchInfo(declaration);
            startStage(stopWatch, "UPDATE_ITEMS", taskId, source.getCustomsNo(), connectionId);
            for (FmsTaxRefundCustomsItem item : items) {
                itemMapper.updateById(item);
            }
            startStage(stopWatch, "AUDIT_AND_MATCH_EXCEPTION", taskId, source.getCustomsNo(), connectionId);
            writeLog(declaration, "IMPORT", null, status, taskId, requestNo, "CUSTOMS_IMPORT_SUCCESS", user);
            return new FmsTaxRefundCustomsSaveResult(declaration.getId(), status,
                    matchDetailMapper.countExceptionByDeclarationId(user.getOrgId(), declaration.getId()) > 0);
        } catch (RuntimeException e) {
            log.warn("电子报关单事务方法异常，taskId={}, customsNo={}, connectionId={}, failedStage={}, reason={}",
                    taskId, source.getCustomsNo(), connectionId, stopWatch.currentTaskName(), e.getMessage());
            throw e;
        } finally {
            if (stopWatch.isRunning()) {
                stopWatch.stop();
            }
            String stageTimes = Arrays.stream(stopWatch.getTaskInfo())
                    .map(task -> task.getTaskName() + "=" + task.getTimeMillis() + "ms")
                    .collect(Collectors.joining(", "));
            // 方法体结束不代表事务已提交，提交或回滚由调用方在代理返回后确认。
            log.info("电子报关单事务方法体结束，taskId={}, customsNo={}, connectionId={}, elapsedMs={}, stageTimes={}",
                    taskId, source.getCustomsNo(), connectionId, stopWatch.getTotalTimeMillis(), stageTimes);
        }
    }

    /**
     * 切换计时阶段，并在阻塞发生前输出阶段及连接 ID，便于定位持锁方。
     */
    private void startStage(StopWatch stopWatch, String stage, Long taskId, String customsNo, Long connectionId) {
        if (stopWatch.isRunning()) {
            stopWatch.stop();
        }
        stopWatch.start(stage);
        log.info("电子报关单事务阶段开始，taskId={}, customsNo={}, connectionId={}, stage={}",
                taskId, customsNo, connectionId, stage);
    }

    public void writeLog(FmsTaxRefundCustomsDeclaration declaration, String action, Integer before, Integer after,
                         Long taskId, String requestNo, String message, SecurityUserInfo user) {
        FmsTaxRefundCustomsStatusLog log = new FmsTaxRefundCustomsStatusLog();
        log.setId(IdWorker.getId());
        log.setTenantId(user.getTenantId());
        log.setOrgId(user.getOrgId());
        log.setBizId(declaration.getId());
        log.setBizNo(declaration.getCustomsNo());
        log.setActionType(action);
        log.setBeforeStatus(before);
        log.setAfterStatus(after);
        log.setImportTaskId(taskId);
        log.setRequestNo(requestNo);
        log.setDetailMessage(message);
        statusLogMapper.insert(log);
    }

    /**
     * 记录无法落业务主表的重复导入审计。
     */
    public void writeSkipLog(String customsNo, String action, Long taskId, String requestNo,
                             String message, SecurityUserInfo user) {
        FmsTaxRefundCustomsStatusLog log = new FmsTaxRefundCustomsStatusLog();
        log.setId(IdWorker.getId());
        log.setTenantId(user.getTenantId());
        log.setOrgId(user.getOrgId());
        log.setBizNo(customsNo);
        log.setActionType(action);
        log.setImportTaskId(taskId);
        log.setRequestNo(requestNo);
        log.setDetailMessage(message);
        statusLogMapper.insert(log);
    }
}
