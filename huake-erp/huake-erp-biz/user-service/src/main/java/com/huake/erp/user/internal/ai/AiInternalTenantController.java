package com.huake.erp.user.internal.ai;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.dao.AiInternalTenantMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 供 jh-ai 经 Nacos 调用：企业名单。由 AiInternalSignFilter 验签，不要求用户令牌。
 *
 * @author ai
 * @since 2026-11-15
 */
@RestController
@Api(tags = "内部接口-AI 平台企业名单")
@RequestMapping("/internal/ai/tenants")
public class AiInternalTenantController {

    private static final long MAX_PAGE_SIZE = 500;
    private static final int MAX_IDS = 500;

    @Resource
    private AiInternalTenantMapper aiInternalTenantMapper;

    /**
     * 分页读取企业名单
     *
     * @param req 条件
     * @return { total, list }
     */
    @IgnoreAuth
    @PostMapping("page")
    @ApiOperation("分页读取企业名单（jh-ai）")
    public BaseResult<AiTenantPageVo> page(@RequestBody AiTenantPageReqVo req) {
        if (req.getTenantIds() != null && req.getTenantIds().size() > MAX_IDS) {
            return BaseResult.ofFail("tenantIds 最多 " + MAX_IDS + " 个");
        }
        long size = Math.min(Math.max(req.getPageSize(), 1), MAX_PAGE_SIZE);
        Page<AiTenantBriefVo> page = aiInternalTenantMapper.page(new Page<>(Math.max(req.getPageNum(), 1), size), req);
        return BaseResult.ofSuccess(new AiTenantPageVo(page.getTotal(), page.getRecords()));
    }
}
