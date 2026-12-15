package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmFollowUpRecordModuleMapper;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordModuleDelReqVo;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordModulePageSelVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordModuleMethodRespVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordModuleRespVo;
import com.huake.erp.mail.api.feign.RemoteMailReceiveRecordService;
import com.huake.erp.mail.api.enums.MailMarkTypeEnum;
import com.huake.erp.mail.api.vo.MailMarkVo;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysDictTypeService;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 模块跟进记录服务类
 *
 * @author heyangyang
 * @since 2025-02-24
 */
@Service
public class CrmFollowUpRecordModuleService {

    @Resource
    private CrmFollowUpRecordModuleMapper crmFollowUpRecordModuleMapper;
    @Resource
    private CrmValueCommonService crmValueCommonService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private CrmSpecialValueCommonService crmSpecialValueCommonService;
    @Resource
    private CrmContactRecordService crmContactRecordService;
    @Resource
    private RemoteMailReceiveRecordService remoteMailReceiveRecordService;
    @Resource
    private SysDictTypeService dictTypeService;

    private static final String MAIL_RECORD_NAME = "邮件跟进";

    /**
     * 模块客户跟进记录分页查询
     *
     * @param pageSelVo 分页查询条件
     * @return 返回数据
     */
    public BaseResult<Page<CrmFollowUpRecordModuleRespVo>> page(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        Page<CrmFollowUpRecordModuleRespVo> page = new Page<>(pageSelVo.getPageNum(), pageSelVo.getPageSize());
        setParamValue(pageSelVo);
        if (pageSelVo.getMail() && NumberConstants.INTEGER_ONE.equals(pageSelVo.getIsInto())) {
            // 跟进记录-邮件跟进只查询发件，不查询收件
            return BaseResult.ofSuccess(page);
        }
        Page<CrmFollowUpRecordModuleRespVo> result = crmFollowUpRecordModuleMapper.page(page, pageSelVo);
        if (CollUtil.isNotEmpty(result.getRecords())) {
            // 设置分管人
            crmValueCommonService.setChargeUserName(result.getRecords(),
                    CrmFollowUpRecordModuleRespVo::getCustomerId, CrmFollowUpRecordModuleRespVo::setChargeUserName);
            // 设置私海所属部门
            crmValueCommonService.setUserIdChargeDeptName(result.getRecords(),
                    CrmFollowUpRecordModuleRespVo::getCreateBy, CrmFollowUpRecordModuleRespVo::setDeptName);
            // 设置国家
            crmValueCommonService.setCountryName(result.getRecords(),
                    CrmFollowUpRecordModuleRespVo::getCustomerId, CrmFollowUpRecordModuleRespVo::setCountryName);
            // 设置成交状态
            crmValueCommonService.setDealStatusName(result.getRecords(),
                    CrmFollowUpRecordModuleRespVo::getDealStatus, CrmFollowUpRecordModuleRespVo::setDealStatusName);
            // 邮件联系人设置
//            crmSpecialValueCommonService.setMailContactName(result.getRecords(), CrmFollowUpRecordModuleRespVo::getId, CrmFollowUpRecordModuleRespVo::getCustomerId,
//                    customer -> NumberConstants.INTEGER_ONE.equals(customer.getRecordType()), CrmFollowUpRecordModuleRespVo::setContactName);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 客户跟进方式获取
     *
     * @param pageSelVo 查询条件
     * @return 客户跟进方式
     */
    public BaseResult<List<CrmFollowUpRecordModuleMethodRespVo>> count(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        // 获取全部的跟进方式 页面显示所有
        List<SysDictData> dictDataList = dictTypeService.getDictDatas(DictDataEnum.FOLLOW_UP_TYPE.getDictType());
        List<String> dictDataNameList = dictDataList.stream().map(SysDictData::getDictLabel).sorted().collect(Collectors.toList());
        dictDataNameList.add(MAIL_RECORD_NAME);
        setParamValue(pageSelVo);

        // 获取数量
        List<CrmFollowUpRecordModuleMethodRespVo> data = crmFollowUpRecordModuleMapper.count(pageSelVo);
        Map<String, Integer> dictDataNumMap = data.stream().collect(Collectors.toMap(CrmFollowUpRecordModuleMethodRespVo::getFollowUpModeName, CrmFollowUpRecordModuleMethodRespVo::getCount));

        // 返回数据调整
        List<CrmFollowUpRecordModuleMethodRespVo> result = Lists.newArrayList();
        CrmFollowUpRecordModuleMethodRespVo all = new CrmFollowUpRecordModuleMethodRespVo();
        all.setCount(data.stream().mapToInt(CrmFollowUpRecordModuleMethodRespVo::getCount).sum());
        all.setFollowUpModeName("全部");
        result.add(0, all);
        for (String dictDataName : dictDataNameList) {
            CrmFollowUpRecordModuleMethodRespVo dictData = new CrmFollowUpRecordModuleMethodRespVo();
            dictData.setFollowUpModeName(dictDataName);
            dictData.setCount(dictDataNumMap.getOrDefault(dictDataName, NumberConstants.INTEGER_ZERO));
            result.add(dictData);
        }

        return BaseResult.ofSuccess(result);
    }

    /**
     * 跟进记录删除
     *
     * @param delReqVos 删除条件
     * @return 是否删除成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> delete(List<CrmFollowUpRecordModuleDelReqVo> delReqVos) {
        if (CollUtil.isEmpty(delReqVos)) {
            return BaseResult.ofSuccess();
        }
        List<Long> contactRecordIds = delReqVos.stream()
                .filter(o -> Objects.equals(o.getRecordType(), NumberConstants.TWO))
                .map(CrmFollowUpRecordModuleDelReqVo::getId)
                .toList();

        // 删除联系记录
        crmContactRecordService.delete(contactRecordIds);

        // 删除邮件
        List<MailVo> removeMailVos = delReqVos.stream()
                .filter(r -> Objects.equals(r.getRecordType(), NumberConstants.INTEGER_ONE))
                .map(c -> MailVo.builder().mailId(c.getId()).dispenseType(c.getDispenseType()).build())
                .distinct().collect(Collectors.toList());
        MailMarkVo markVo = new MailMarkVo();
        markVo.setMailVos(removeMailVos);
        markVo.setMarkType(MailMarkTypeEnum.DEPRECATED.getKey());
        markVo.setMarkValue(Boolean.TRUE);
        // 邮件发送删除
        remoteMailReceiveRecordService.batchFlagMail(markVo);
        return BaseResult.ofSuccess();
    }

    /**
     * 设置参数信息
     *
     * @param pageSelVo 查询参数
     */
    public void setParamValue(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pageSelVo.setOrgId(user.getOrgId());
        pageSelVo.setTenantId(user.getTenantId());
        if (Objects.nonNull(pageSelVo.getEndDate())) {
            pageSelVo.setEndDate(DateUtils.addDays(pageSelVo.getEndDate(), 1));
        }

        //根据权限过滤可见部门列表（包含子部门）
        List<Long> deptIds = pageSelVo.getDeptIds();
        if (CollUtil.isNotEmpty(deptIds)) {
            List<Long> userIdsByDeptIds = sysDeptService.getUserIdsByDeptIds(deptIds);
            if (CollUtil.isNotEmpty(deptIds) && CollUtil.isEmpty(userIdsByDeptIds)) {
                userIdsByDeptIds.add(NumberConstants.LONG_ONE);
            }
            pageSelVo.setDeptUserIds(userIdsByDeptIds);

        }
        // 全部中不包含邮件，全部、线上跟进、电话跟进、面谈跟进、社媒跟进、其他跟进仅查询联系记录
        if (StringUtils.equals(MAIL_RECORD_NAME, pageSelVo.getFollowUpModeName())) {
            pageSelVo.setRecord(Boolean.FALSE);
            pageSelVo.setMail(Boolean.TRUE);
        }

    }
}
