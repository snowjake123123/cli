package com.huake.erp.user.internal.ai;

import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.dao.AiInternalOrgMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 供 jh-ai 经 Nacos 调用：公司（组织）名单。由 AiInternalSignFilter 验签，不要求用户令牌。
 *
 * @author ai
 * @since 2026-11-24
 */
@RestController
@Api(tags = "内部接口-AI 平台公司名单")
@RequestMapping("/internal/ai/orgs")
public class AiInternalOrgController {

    private static final int MAX_IDS = 500;

    @Resource
    private AiInternalOrgMapper aiInternalOrgMapper;

    /**
     * 按 ID 批量查公司名称
     *
     * @param req 公司 ID
     * @return 存在的公司
     */
    @IgnoreAuth
    @PostMapping("by-ids")
    @ApiOperation("按 ID 批量查公司名称（jh-ai）")
    public BaseResult<List<AiOrgBriefVo>> byIds(@RequestBody AiOrgQueryVo req) {
        List<Long> ids = req.getOrgIds();
        if (ids == null || ids.isEmpty()) {
            return BaseResult.ofSuccess(List.of());
        }
        if (ids.size() > MAX_IDS) {
            return BaseResult.ofFail("orgIds 最多 " + MAX_IDS + " 个");
        }
        return BaseResult.ofSuccess(aiInternalOrgMapper.byIds(ids));
    }
}
