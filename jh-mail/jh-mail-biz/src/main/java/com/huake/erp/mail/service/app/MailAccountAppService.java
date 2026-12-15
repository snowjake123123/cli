package com.huake.erp.mail.service.app;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.dao.app.MailAccountAppMapper;
import com.huake.erp.mail.vo.app.resp.AccountDistributeAppRespVo;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * app移动端获取接口服务
 *
 * @author heyangyang
 * @since 2024-01-25
 */
@Service
public class MailAccountAppService {

    @Resource
    private MailAccountAppMapper mailAccountAppMapper;

    /**
     * 分配邮箱账号
     *
     * @return
     */
    public BaseResult<List<AccountDistributeAppRespVo>> distribute() {
        Long orgId = SecurityUtil.getUser().getOrgId();
        return BaseResult.ofSuccess(mailAccountAppMapper.distribute(orgId));
    }
}
