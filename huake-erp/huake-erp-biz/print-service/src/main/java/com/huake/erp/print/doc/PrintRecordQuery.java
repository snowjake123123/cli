package com.huake.erp.print.doc;

import com.huake.erp.model.base.vo.KeywordVo;

/**
 * 设计器搜索真实单据
 *
 * @param keyword 关键字（单号、客户等，与列表页的关键字一致）
 * @param orgId   组织：登录用户的当前组织
 * @param page    页码，从 1 开始
 * @param size    每页条数
 * @author kian
 * @since 2026-11-02
 */
public record PrintRecordQuery(String keyword, Long orgId, int page, int size) {

    /**
     * 列表查询条件带上关键字和当前组织。
     * 列表页的当前组织由控制器切面（SearchParamAspect）填进 KeywordVo；取数器直接调列表服务、不经过控制器，
     * 不填的话会查出同租户其他组织的单据，所以每个取数器的 records 都要经过这里。
     *
     * @param req 列表查询条件
     * @param <T> 查询条件类型
     * @return 同一个查询条件
     */
    public <T extends KeywordVo> T scoped(T req) {
        req.setKeyword(keyword);
        req.setOrgId(orgId);
        return req;
    }
}
