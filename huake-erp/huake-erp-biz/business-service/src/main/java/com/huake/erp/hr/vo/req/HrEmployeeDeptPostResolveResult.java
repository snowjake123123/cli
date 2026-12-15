package com.huake.erp.hr.vo.req;

import cn.hutool.core.collection.CollUtil;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 员工导入「部门/岗位解析」阶段的可观测性结果。
 *
 * <p>只服务于日志输出：记录每一行的解析结论与原因分布，用于在日志中分析
 * 「部门/岗位为什么没有导入」。不参与任何业务判断与数据落库。</p>
 *
 * @author kimi
 */
@Getter
public class HrEmployeeDeptPostResolveResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 明细日志最大输出条数，避免整列填错时刷屏 */
    public static final int DETAIL_LOG_LIMIT = 20;

    /**
     * 本次导入所属组织ID（仅用于日志定位问题数据属于哪个组织）
     */
    @Getter
    private Long orgId;

    /**
     * 失败原因 -> 行数
     */
    private final Map<String, Integer> failReasonCount = new LinkedHashMap<>();

    /** 部门解析成功行数 */
    private int deptHit;
    /** 岗位解析成功行数 */
    private int postHit;
    /** 部门为空行数 */
    private int deptBlank;
    /** 岗位为空行数（含部门为空导致的未校验） */
    private int postBlank;
    /** 部门为空且岗位为空行数 */
    private int bothBlank;
    /** 部门命中但岗位为空的行数（静默场景，最需要暴露） */
    private int postNullButDeptPresent;
    /** 跳过模式跳过的行数 */
    private int skippedRows;
    /** 总行数 */
    private int totalRows;

    /**
     * 失败明细（受 {@link #DETAIL_LOG_LIMIT} 限制）
     */
    private final List<String> failDetails = CollUtil.newArrayList();

    /**
     * 被截断的明细条数，> 0 表示还有更多同类问题未打印
     */
    private int truncatedCount;

    public void addTotalRow() {
        totalRows++;
    }

    public void addDeptHit() {
        deptHit++;
    }

    public void addPostHit() {
        postHit++;
    }

    public void addDeptBlank() {
        deptBlank++;
    }

    public void addPostBlank() {
        postBlank++;
    }

    public void addBothBlank() {
        bothBlank++;
    }

    public void addPostNullButDeptPresent() {
        postNullButDeptPresent++;
    }

    public void addSkippedRow() {
        skippedRows++;
    }

    /**
     * 设置组织ID，必须在任何 addFail / addTotalRow 之前调用。
     */
    public void initOrg(Long orgId) {
        this.orgId = orgId;
    }

    /**
     * 累计一次失败原因，并登记明细（超过上限的只计数不记明细）。
     */
    public void addFail(String reason, String detail) {
        failReasonCount.merge(reason, 1, Integer::sum);
        if (failDetails.size() < DETAIL_LOG_LIMIT) {
            failDetails.add(detail);
        } else {
            truncatedCount++;
        }
    }

    /**
     * 是否存在任意一种解析失败。
     */
    public boolean hasAnyFail() {
        return !failReasonCount.isEmpty();
    }

    /**
     * 是否存在需要输出的内容。
     */
    public boolean isEmpty() {
        return totalRows == 0;
    }

    /**
     * 汇总为一行可直接打印的文本。
     */
    public String summary() {
        return "totalRows=" + totalRows
                + ", deptHit=" + deptHit
                + ", postHit=" + postHit
                + ", deptBlank=" + deptBlank
                + ", postBlank=" + postBlank
                + ", bothBlank=" + bothBlank
                + ", postNullButDeptPresent=" + postNullButDeptPresent
                + ", skippedRows=" + skippedRows
                + ", failReasonCount=" + failReasonCount;
    }
}
