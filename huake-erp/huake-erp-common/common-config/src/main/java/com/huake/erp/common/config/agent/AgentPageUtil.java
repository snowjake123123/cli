package com.huake.erp.common.config.agent;

import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.vo.agent.AgentPageReqVo;

/**
 * AI Agent 分页参数钳制：默认 20 条，上限 50 条，页码最小 1
 *
 * @author kian
 * @since 2026-10-20
 */
public final class AgentPageUtil {

    private AgentPageUtil() {
    }

    /**
     * 钳制分页参数（原地修改）
     *
     * @param reqVo 分页请求
     */
    public static void clamp(AgentPageReqVo reqVo) {
        reqVo.setPageNum(pageNum(reqVo.getPageNum()));
        reqVo.setPageSize(pageSize(reqVo.getPageSize()));
    }

    /**
     * 合法页码
     *
     * @param pageNum 原始页码
     * @return 页码
     */
    public static int pageNum(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1 : pageNum;
    }

    /**
     * 合法每页条数
     *
     * @param pageSize 原始每页条数
     * @return 每页条数
     */
    public static int pageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return AgentCons.DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, AgentCons.MAX_PAGE_SIZE);
    }
}
