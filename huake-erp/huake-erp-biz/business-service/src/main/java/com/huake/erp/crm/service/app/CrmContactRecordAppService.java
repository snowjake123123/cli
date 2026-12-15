package com.huake.erp.crm.service.app;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.app.CrmContactRecordAppMapper;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmContactRecordUpsertVo;
import com.huake.erp.crm.vo.req.app.CrmContactRecordUpsertAppVo;
import com.huake.erp.crm.vo.resp.CrmContactRecordDetailVo;
import com.huake.erp.crm.vo.resp.CrmContactRecordRespVo;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.CrmFollowupLedgerService;
import com.huake.erp.system.service.SysContactService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 移动端联系记录服务
 *
 * @author heyangyang
 * @since 2024-01-30
 */

@Service
public class CrmContactRecordAppService extends ServiceImpl<CrmContactRecordAppMapper, CrmContactRecord> {

    @Resource
    private CrmCustomerBaseAppService crmCustomerBaseAppService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;
    @Resource
    private CrmFollowupLedgerService crmFollowupLedgerService;

    @Resource
    private SysContactService sysContactService;

    /**
     * 客户联系记录新增
     *
     * @param upsertVo 参数
     * @return 返回结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(CrmContactRecordUpsertAppVo upsertVo) {
        // 数据校验 客户是否存在及正确
        upsertVo.setCurrentCustomerId(upsertVo.getCustomerId());
        BaseResult<Object> result = checkBaseData(upsertVo);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 联系记录新增
        CrmContactRecord recordUpsertVo = new CrmContactRecordUpsertVo();
        BeanUtil.copyProperties(upsertVo, recordUpsertVo);
        SecurityUserInfo user = SecurityUtil.getUser();
        recordUpsertVo.setCreateName(user.getOriginalUser().getRealName());
        recordUpsertVo.setCreateBy(user.getOriginalUser().getUserId());
        recordUpsertVo.setCreateTime(new Date());
        setAttachment(recordUpsertVo, upsertVo);
        save(recordUpsertVo);

        // 更新客户联系时间
        crmFollowedUpCommonService.recordContactSuccess(recordUpsertVo, user.getOrgId(), user.getTenantId());

        // 附件处理
        upsertVo.setRecordId(recordUpsertVo.getRecordId());
        sysFileService.updateFileRelated(upsertVo.getFileReq(), upsertVo.getRecordId());

        // 更新覆盖联系人信息
        updateContactType(upsertVo);
        return BaseResult.ofSuccess();
    }

    /**
     * 客户联系记录修改
     *
     * @param upsertVo 参数
     * @return 返回结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(CrmContactRecordUpsertAppVo upsertVo) {
        // 数据校验 客户是否存在及正确
        BaseResult<Object> result = checkBaseData(upsertVo);
        if (Objects.nonNull(result)) {
            return result;
        }

        result = checkAffiliation(upsertVo.getRecordId());
        if (Objects.nonNull(result)) {
            return result;
        }

        // 联系记录新增
        CrmContactRecord recordUpsertVo = new CrmContactRecordUpsertVo();
        BeanUtil.copyProperties(upsertVo, recordUpsertVo);
        setAttachment(recordUpsertVo, upsertVo);
        recordUpsertVo.setCreateTime(null);
        recordUpsertVo.setCreateBy(null);
        updateById(recordUpsertVo);

        // 附件处理
        sysFileService.updateFileRelated(upsertVo.getFileReq(), upsertVo.getRecordId());

        // 更新覆盖联系人信息
        updateContactType(upsertVo);
        return BaseResult.ofSuccess();
    }

    /**
     * 根據记录id获取记录信息
     *
     * @param recordId 记录id
     * @return 返回结果
     */
    public BaseResult<CrmContactRecordDetailVo> detail(Long recordId) {
        CrmContactRecordRespVo crmContactRecord = baseMapper.getDetailByRecordId(recordId);
        if (Objects.isNull(crmContactRecord)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CONTACT_RECORD_NOT_EXISTS);
        }

        CrmContactRecordDetailVo result = new CrmContactRecordDetailVo();
        result.setContactRecord(crmContactRecord);
        result.setFiles(fileRelatedSearchService.getFullFileByObjId(recordId));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 校验客户联系记录
     *
     * @param customerId 客户id
     * @param removeIds  要删除的数据主键集合
     * @return 是否有错
     */
    public BaseResult<Object> checkData(Long customerId, List<Long> removeIds) {
        if (CollUtil.isEmpty(removeIds) || Objects.isNull(customerId)) {
            return null;
        }

        LambdaQueryWrapper<CrmContactRecord> lambdaQueryWrapper = new LambdaQueryWrapper<CrmContactRecord>()
                .select(CrmContactRecord::getCreateBy)
                .eq(CrmContactRecord::getCustomerId, customerId)
                .in(CrmContactRecord::getRecordId, removeIds);

        List<CrmContactRecord> list = list(lambdaQueryWrapper);
        // 判断联系记录是否属于当前客户
        if (!Objects.equals(list.size(), removeIds.size())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CONTACT_RECORD_NOT_ONESELF);
        }
        return null;
    }

    /**
     * 基础数据校验
     *
     * @param upsertVo 参数
     * @return 是否有误
     */
    private BaseResult<Object> checkBaseData(CrmContactRecordUpsertAppVo upsertVo) {
        CrmCustomerBase customerBase = crmCustomerBaseAppService.getById(upsertVo.getCustomerId());
        if (Objects.isNull(customerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        if (!Objects.equals(upsertVo.getCurrentCustomerId(), customerBase.getCustomerId())) {
            return BaseResult.ofFail(CustomerErrorCode.E26303);
        }
        return null;
    }

    /**
     * 是否含有附件
     *
     * @param recordUpsertVo 联系记录
     * @param upsertVo       更新参数
     */
    private void setAttachment(CrmContactRecord recordUpsertVo, CrmContactRecordUpsertAppVo upsertVo) {
        recordUpsertVo.setHasAttachment(Boolean.FALSE);
        if (CollUtil.isNotEmpty(upsertVo.getFileIds())) {
            recordUpsertVo.setHasAttachment(Boolean.TRUE);
        }
    }


    /**
     * 更新联系人信息
     *
     * @param upsertVo 更新操作
     */
    private void updateContactType(CrmContactRecordUpsertAppVo upsertVo) {
        if (ObjectUtil.isNotNull(upsertVo.getContactTypeFiledValue())
                && ObjectUtil.isNotNull(upsertVo.getContactTypeFiledValue().getValue())) {
            sysContactService.updateContactType(upsertVo.getContactTypeFiledValue());

        }
    }

    /**
     * 校验是否可以编辑
     *
     * @param recordId 联系记录id
     * @return 是否有误
     */
    private BaseResult<Object> checkAffiliation(Long recordId) {
        CrmContactRecord crmContactRecord = getById(recordId);

        if (Objects.isNull(crmContactRecord)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CONTACT_RECORD_NOT_EXISTS);
        }
        return null;
    }

    /**
     * 删除联系记录
     *
     * @param contactRecordIds 联系记录主键id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Long> contactRecordIds) {
        if (CollUtil.isEmpty(contactRecordIds)) {
            return;
        }
        List<CrmContactRecord> records = listByIds(contactRecordIds);
        if (records.isEmpty()) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        crmFollowupLedgerService.prepareContactDeletion(records, user.getOrgId(), user.getTenantId());
        // 删除附件
        sysFileService.deleteFileByObjIds(contactRecordIds);

        //删除联系记录
        removeByIds(contactRecordIds);
        crmFollowedUpCommonService.contactDeleted(records, user.getOrgId(), user.getTenantId());
    }
}
