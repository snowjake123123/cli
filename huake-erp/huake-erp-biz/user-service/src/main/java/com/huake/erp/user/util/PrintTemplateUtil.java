package com.huake.erp.user.util;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.model.system.entity.SysPrintTemplate;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author wangkai
 * @since 2023-08-08
 */
public final class PrintTemplateUtil {
    private PrintTemplateUtil() {
    }

    /**
     * 数据源字段分隔符
     */
    public static final String COLUMN_SPLIT_STR = StrPool.COLON;

    /**
     * 绑定字段提取正则
     */
    private static final String BIND_PATTERN = "\"field\":\"(.*?)\"";

    /**
     * 提取模板内容的所有绑定
     *
     * @param templateContent 模板内容
     * @return String list
     */
    public static List<String> getBindList(String templateContent) {
        Pattern pattern = Pattern.compile(BIND_PATTERN);
        Matcher match = pattern.matcher(templateContent);
        List<String> bindList = new ArrayList<>();
        while (match.find()) {
            bindList.add(match.group(1));
        }
        return bindList;
    }

    /**
     * 根据数据源分组
     *
     * @param template 打印模板对象
     * @return 数据源代码: 字段列表
     */
    public static Map<String, List<String>> getBindGroupByData(SysPrintTemplate template) {
        String templateContent = template.getTemplateContent();
        List<String> bindList = getBindList(templateContent);
        Map<String, List<String>> dataMap = new HashMap<>();
        for (String bind : bindList) {
            String dataCode = CharSequenceUtil.split(bind, COLUMN_SPLIT_STR).get(0);
            List<String> list = dataMap.getOrDefault(dataCode, new ArrayList<>());
            list.add(bind);
            dataMap.put(dataCode, list);
        }
        return dataMap;
    }

    /**
     * 获取打印模板绑定的数据源代码
     *
     * @param dataGroupMap 数据源分组
     * @return 数据源代码list
     */
    public static List<String> getTemplateDataCode(Map<String, List<String>> dataGroupMap) {
        return dataGroupMap.keySet().stream().filter(CharSequenceUtil::isNotBlank).toList();
    }

    /**
     * 检查是否需要移除印章
     *
     * @param billId              单据ID
     * @param approvalSealControl 审批印模控制配置（逗号分隔的billId列表）
     * @param previewSealControl  预览印模控制配置（逗号分隔的billId列表）
     * @param orderFlowStatus     审批流状态
     * @return true-移除印章，false-展示印章
     */
    public static boolean checkNeedRemoveSeal(String billId, String approvalSealControl,
                                              String previewSealControl, Integer orderFlowStatus) {
        // 判断当前billId是否在配置的列表中
        boolean inApprovalControl = StrUtil.isNotBlank(approvalSealControl)
                && StrUtil.split(approvalSealControl, ",").contains(billId);
        boolean inPreviewControl = StrUtil.isNotBlank(previewSealControl)
                && StrUtil.split(previewSealControl, ",").contains(billId);

        // 如果只有预览控制开启，则直接展示（不移除）
        if (inPreviewControl && !inApprovalControl) {
            return false;
        }

        // 其他情况（都未开启、都开启、只有审批开启）走默认审批逻辑：只有审批通过才展示（不移除）
        return !isApprovedStatus(orderFlowStatus);
    }

    /**
     * 判断是否为已审批状态（可以展示印章的状态）
     * EMPTY: 无审批流/审批流为空
     * AGREED: 审批已通过
     *
     * @param orderFlowStatus 审批流状态
     * @return true-已审批状态可展示印章，false-未审批不可展示
     */
    public static boolean isApprovedStatus(Integer orderFlowStatus) {
        return Objects.equals(orderFlowStatus, PcsFlowStateEnum.EMPTY.getCode())
                || Objects.equals(orderFlowStatus, PcsFlowStateEnum.AGREED.getCode());
    }
}
