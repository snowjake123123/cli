package com.huake.erp.edm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.EdmEmailCampaignRecipientMapper;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmEmailCampaignRecipient;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 邮件营销活动收件人表(EdmEmailCampaignRecipient)表服务实现类
 *
 * @author makejava
 * @since 2024-07-03
 */
@Service
public class EdmEmailCampaignRecipientService extends ServiceImpl<EdmEmailCampaignRecipientMapper, EdmEmailCampaignRecipient>
        implements IService<EdmEmailCampaignRecipient> {
    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    public BaseResult<EdmEmailCampaignRecipient> getEdmEmailCampaignRecipientById(Long id) {
        EdmEmailCampaignRecipient edmEmailCampaignRecipient = baseMapper.getEdmEmailCampaignRecipientById(id);
        if (Objects.isNull(edmEmailCampaignRecipient)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(edmEmailCampaignRecipient);
    }

    /**
     * 分页查询
     *
     * @param edmEmailCampaignRecipient 筛选条件
     * @return 查询结果
     */

    public BaseResult<List<EdmEmailCampaignRecipient>> getEdmEmailCampaignRecipientByList(EdmEmailCampaignRecipient edmEmailCampaignRecipient) {
        return BaseResult.ofSuccess(baseMapper.getEdmEmailCampaignRecipientList(edmEmailCampaignRecipient));
    }

    /**
     * 新增数据
     *
     * @param edmEmailCampaignRecipient 实例对象
     * @return 实例对象
     */

    public BaseResult<EdmEmailCampaignRecipient> insert(EdmEmailCampaignRecipient edmEmailCampaignRecipient) {

        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        edmEmailCampaignRecipient.setOrgId(orgId);
        baseMapper.insert(edmEmailCampaignRecipient);

        return BaseResult.ofSuccess(edmEmailCampaignRecipient);
    }

    /**
     * 修改数据
     *
     * @param edmEmailCampaignRecipient 实例对象
     * @return 实例对象
     */

    public BaseResult<EdmEmailCampaignRecipient> update(EdmEmailCampaignRecipient edmEmailCampaignRecipient) {
        baseMapper.updateById(edmEmailCampaignRecipient);
        return BaseResult.ofSuccess(edmEmailCampaignRecipient);
    }

    /**
     * 通过主键删除数据
     *
     * @return 是否成功
     */

    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        int delete = baseMapper.deleteByIds(idList);
        return BaseResult.ofSuccess(delete);
    }
}
