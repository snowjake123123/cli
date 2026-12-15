package com.huake.erp.hr.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.business.service.print.PrintSignatureConstants;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordDetailResp;
import com.huake.erp.workflow.service.PcsHiExecutionService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2026-05-26
 */
public class ApprovePrintUtil {

    /**
     * 每一行展示的审批数量
     */
    private static final int APPROVE_GROUP_SIZE = 3;

    /**
     * 通用：构建审批打印信息（所有单据共用）
     *
     * @param orderId 单据ID
     * @return 排版好的审批列表（3个一行）
     */
    public static <T> List<T> buildApproveList(PcsHiExecutionService hiExecutionService,
                                               Long orderId,
                                               Class<T> approveVoClass) {
        List<PcsAppRecordDetailResp> approveRecords = getLastApproveRecords(hiExecutionService, orderId);
        // 4. 按3个一组构建审批列表
        return buildApproveGroupList(approveRecords, approveVoClass);
    }

    /**
     * 获取最新审批记录
     *
     * @param hiExecutionService
     * @param orderId
     * @return {@link List }<{@link PcsAppRecordDetailResp }>
     */
    public static List<PcsAppRecordDetailResp> getLastApproveRecords(PcsHiExecutionService hiExecutionService, Long orderId) {
        // 1. 获取审批记录
        List<PcsAppRecordDetailResp> records = hiExecutionService.getAppDataRecordDetails(orderId);
        if (CollUtil.isEmpty(records)) {
            return Collections.emptyList();
        }

        // 2. 获取最新执行实例ID
        Long latestExecutionId = getLatestExecutionId(records);
        if (Objects.isNull(latestExecutionId)) {
            return Collections.emptyList();
        }

        // 3. 筛选有效通过记录
        List<PcsAppRecordDetailResp> approveRecords = getValidApproveRecords(records, latestExecutionId);
        if (CollUtil.isEmpty(approveRecords)) {
            return Collections.emptyList();
        }
        return approveRecords;
    }

    /**
     * 获取最新审批实例ID
     */
    private static Long getLatestExecutionId(List<PcsAppRecordDetailResp> records) {
        return records.stream()
                .filter(record -> Objects.nonNull(record.getExecutionId()))
                .max(Comparator.comparing(ApprovePrintUtil::getApproveSortTime, Comparator.nullsFirst(Date::compareTo)))
                .map(PcsAppRecordDetailResp::getExecutionId)
                .orElse(null);
    }

    /**
     * 筛选有效通过的审批记录
     */
    private static List<PcsAppRecordDetailResp> getValidApproveRecords(List<PcsAppRecordDetailResp> records, Long latestExecutionId) {
        return records.stream()
                .filter(record -> Objects.equals(record.getExecutionId(), latestExecutionId))
                .filter(record -> !Objects.equals(record.getAppUserId(), CommonConstants.SYSTEM_BY))
                .filter(record -> Objects.nonNull(record.getAppTime()))
                .filter(ApprovePrintUtil::isApprovePassedRecord)
                .sorted(Comparator.comparing(ApprovePrintUtil::getApproveSortTime, Comparator.nullsLast(Date::compareTo))
                        .thenComparing(PcsAppRecordDetailResp::getAppTime, Comparator.nullsLast(Date::compareTo)))
                .collect(Collectors.toList());
    }

    /**
     * 按每3个一组，构建审批打印列表
     */
    private static <T> List<T> buildApproveGroupList(List<PcsAppRecordDetailResp> approveRecords, Class<T> approveVoClass) {
        List<T> approveList = new ArrayList<>();
        try {
            T row = approveVoClass.getDeclaredConstructor().newInstance();

            for (int i = 0; i < approveRecords.size(); i++) {
                // 每满3个，存入列表并新建行
                if (i > 0 && i % APPROVE_GROUP_SIZE == 0) {
                    approveList.add(row);
                    row = approveVoClass.getDeclaredConstructor().newInstance();
                }

                PcsAppRecordDetailResp record = approveRecords.get(i);
                int level = i + 1;
                String displayName = StrUtil.blankToDefault(record.getDisplayName(),
                        Convert.numberToChinese(level, false) + "级审批");
                String signature = getSignature(level);

                // 反射赋值
                setApproveRowValue(row, i % APPROVE_GROUP_SIZE, signature, displayName);
            }

            // 添加最后一组
            approveList.add(row);
        } catch (Exception e) {
            // 实例化异常，返回空
            return Collections.emptyList();
        }
        return approveList;
    }

    /**
     * 获取签名
     */
    private static String getSignature(Integer signatureIndex) {
        return PrintSignatureConstants.CUSTOM_SIGNATURE
                + signatureIndex
                + StrUtil.UNDERLINE;
    }

    /**
     * 给一行中的3列审批赋值
     */
    private static void setApproveRowValue(Object row, int columnIndex, String signature, String displayName) throws Exception {
        switch (columnIndex) {
            case 0:
                row.getClass().getMethod("setSignature1", String.class).invoke(row, signature);
                row.getClass().getMethod("setDisplayName1", String.class).invoke(row, displayName);
                break;
            case 1:
                row.getClass().getMethod("setSignature2", String.class).invoke(row, signature);
                row.getClass().getMethod("setDisplayName2", String.class).invoke(row, displayName);
                break;
            case 2:
                row.getClass().getMethod("setSignature3", String.class).invoke(row, signature);
                row.getClass().getMethod("setDisplayName3", String.class).invoke(row, displayName);
                break;
            default:
                break;
        }
    }

    /**
     * 获取审批排序时间
     */
    private static Date getApproveSortTime(PcsAppRecordDetailResp record) {
        return Objects.nonNull(record.getCreateTime()) ? record.getCreateTime() : record.getAppTime();
    }

    /**
     * 判断是否为【通过】的审批记录
     */
    private static boolean isApprovePassedRecord(PcsAppRecordDetailResp record) {
        if (Objects.nonNull(record.getApproveResultCode())) {
            return Objects.equals(record.getApproveResultCode(), PcsApproveResultEnum.AGREED.getCode());
        }

        String appResult = record.getAppResult();
        return !StrUtil.containsAny(appResult,
                PcsApproveResultEnum.FORWARD.getDesc(),
                PcsApproveResultEnum.PENDING.getDesc(),
                PcsApproveResultEnum.REJECTED.getDesc(),
                PcsApproveResultEnum.START.getDesc());
    }
}
