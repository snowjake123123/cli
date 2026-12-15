package com.huake.erp.fms.service.workbench;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.workbench.vo.resp.OperationLogRespVo;
import com.huake.erp.fms.workbench.vo.resp.WorkbenchProgressRespVo;
import com.huake.erp.fms.workbench.vo.resp.WorkbenchStatisticsRespVo;
import org.springframework.stereotype.Service;

/**
 * 退税工作台服务。
 * 提供月度统计卡（待配单/已配单/已申报/已退税/备案完成率，月份按出口日期归属，金额千分位）、
 * 退税业务进度（6 节点 + 逾 N + 资料备案块标红）与最近操作记录分页（当月倒序）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Service
public class FmsTaxRefundWorkbenchService {

    /**
     * 月度统计卡：待配单/已配单（电子报关单 match_status）、已申报（退税申报单 declaration_status）、
     * 已退税（到账口径）、备案完成率（备案库 progress=8/8 票数 / 总票数）。
     *
     * @param month 统计月份（yyyy-MM，默认当月）
     * @return 统计卡数据
     */
    public WorkbenchStatisticsRespVo statistics(String month) {
        // TODO 月度统计卡实现
        return null;
    }

    /**
     * 退税业务进度：6 个节点（XML文件导入/合同匹配/发票匹配/退税申报单导入/货物报关单导入/退税资料备案）
     * 数量与跳转链接、逾期票数、资料备案块标红标记。
     *
     * @param month 统计月份（yyyy-MM，默认当月）
     * @return 业务进度数据
     */
    public WorkbenchProgressRespVo progress(String month) {
        // TODO 业务进度实现
        return null;
    }

    /**
     * 最近操作记录分页（当月倒序，默认每页 50 条）。
     *
     * @param month    查询月份（yyyy-MM，默认当月）
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 操作记录分页（operationTime、operationByName、operationType、operationDesc）
     */
    public Page<OperationLogRespVo> operationLogPage(String month, Integer pageNum, Integer pageSize) {
        // TODO 操作记录分页实现
        return null;
    }
}
