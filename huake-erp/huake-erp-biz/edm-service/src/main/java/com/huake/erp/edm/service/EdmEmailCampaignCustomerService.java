package com.huake.erp.edm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.EdmEmailCampaignCustomerMapper;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmEmailCampaignCustomer;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 邮件营销活动客群表(EdmEmailCampaignCustomer)表服务实现类
 *
 * @author makejava
 * @since 2024-07-03
 */
@Service
public class EdmEmailCampaignCustomerService extends ServiceImpl<EdmEmailCampaignCustomerMapper, EdmEmailCampaignCustomer>
        implements IService<EdmEmailCampaignCustomer> {
    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    public BaseResult<EdmEmailCampaignCustomer> getEdmEmailCampaignCustomerById(Long id) {
        EdmEmailCampaignCustomer edmEmailCampaignCustomer = baseMapper.getEdmEmailCampaignCustomerById(id);
        if (Objects.isNull(edmEmailCampaignCustomer)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(edmEmailCampaignCustomer);
    }

    /**
     * 分页查询
     *
     * @param edmEmailCampaignCustomer 筛选条件
     * @return 查询结果
     */

    public BaseResult<List<EdmEmailCampaignCustomer>> getEdmEmailCampaignCustomerByList(EdmEmailCampaignCustomer edmEmailCampaignCustomer) {
        return BaseResult.ofSuccess(baseMapper.getEdmEmailCampaignCustomerList(edmEmailCampaignCustomer));
    }

    /**
     * 新增数据
     *
     * @param edmEmailCampaignCustomer 实例对象
     * @return 实例对象
     */

    public BaseResult<EdmEmailCampaignCustomer> insert(EdmEmailCampaignCustomer edmEmailCampaignCustomer) {

        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        edmEmailCampaignCustomer.setOrgId(orgId);
        baseMapper.insert(edmEmailCampaignCustomer);

        return BaseResult.ofSuccess(edmEmailCampaignCustomer);
    }

    /**
     * 修改数据
     *
     * @param edmEmailCampaignCustomer 实例对象
     * @return 实例对象
     */

    public BaseResult<EdmEmailCampaignCustomer> update(EdmEmailCampaignCustomer edmEmailCampaignCustomer) {
        baseMapper.updateById(edmEmailCampaignCustomer);
        return BaseResult.ofSuccess(edmEmailCampaignCustomer);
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
