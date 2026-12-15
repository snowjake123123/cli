package com.huake.erp.crm.service.app;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.app.CrmOpenPoolAppMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmOpenPool;
import com.huake.erp.crm.enums.CustomerStatOperationRecordEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmOpenPoolService;
import com.huake.erp.crm.service.CrmStatOperationRecordService;
import com.huake.erp.crm.service.CrmStorageCapacityService;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolReceiveReqVo;
import com.huake.erp.crm.vo.req.app.CrmCustomerOpenPoolPageReqVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolPageVo;
import com.huake.erp.crm.vo.resp.app.CrmCustomerOpenPoolPageRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.CrmCompletionRateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.CrmStatArchiveCompletionRateService;
import com.huake.erp.user.entity.SysUser;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 公海客户数据服务类
 *
 * @author heyangyang
 * @since 2024-01-31
 */

@Service
public class CrmOpenPoolAppService extends ServiceImpl<CrmOpenPoolAppMapper, CrmOpenPool> {
    @Resource
    private CrmCustomerBaseAppService crmCustomerBaseAppService;
    @Resource
    private CrmChargeUserAppService crmChargeUserAppService;
    @Resource
    private CrmStorageCapacityService crmStorageCapacityService;
    @Resource
    private CrmStatOperationRecordService crmStatOperationRecordService;
    @Resource
    private CrmStatArchiveCompletionRateService crmStatArchiveCompletionRateService;
    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;

    public BaseResult<Page<CrmCustomerOpenPoolPageRespVo>> page(CrmCustomerOpenPoolPageReqVo reqVo) {
        CrmOpenPoolQueryReqVo crmOpenPoolQueryReqVo = new CrmOpenPoolQueryReqVo();
        crmOpenPoolQueryReqVo.setPageNum(reqVo.getPageNum());
        crmOpenPoolQueryReqVo.setPageSize(reqVo.getPageSize());
        crmOpenPoolQueryReqVo.setDeptIds(Objects.nonNull(reqVo.getDeptId()) ? Lists.newArrayList(reqVo.getDeptId()) : null);
        crmOpenPoolQueryReqVo.setDealStatusList(Objects.nonNull(reqVo.getDealStatus()) ? Lists.newArrayList(reqVo.getDealStatus()) : null);
        crmOpenPoolQueryReqVo.setTraceStatusList(StrUtil.isNotEmpty(reqVo.getTraceStatus()) ? Lists.newArrayList(reqVo.getTraceStatus()) : null);
        crmOpenPoolQueryReqVo.setCustomerLevelList(Objects.nonNull(reqVo.getCustomerLevel()) ? Lists.newArrayList(reqVo.getCustomerLevel()) : null);
        crmOpenPoolQueryReqVo.setChargeUserIds(reqVo.getChargeUserIds());
        crmOpenPoolQueryReqVo.setKeyword(reqVo.getKeyword());
        // 统一 SQL / ES 对空值及无效排序参数的处理，保留旧客户端默认排序。
        crmOpenPoolQueryReqVo.setContactDataSort(normalizeSort(reqVo.getContactDataSort()));
        crmOpenPoolQueryReqVo.setReleaseDataSort(normalizeSort(reqVo.getReleaseDataSort()));
        Page<CrmOpenPoolPageVo> openPoolList = crmOpenPoolService.getOpenPoolList(crmOpenPoolQueryReqVo);
        List<CrmOpenPoolPageVo> records = openPoolList.getRecords();
        Page<CrmCustomerOpenPoolPageRespVo> result = new Page<>(openPoolList.getCurrent(), openPoolList.getSize(), openPoolList.getTotal());
        if (CollUtil.isNotEmpty(records)) {
            List<CrmCustomerOpenPoolPageRespVo> respVos = records.stream().map(r -> {
                CrmCustomerOpenPoolPageRespVo respVo = new CrmCustomerOpenPoolPageRespVo();
                BeanUtil.copyProperties(r, respVo);
                respVo.setReleaseDate(r.getReleaseTime());
                return respVo;
            }).collect(Collectors.toList());
            result.setRecords(respVos);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 排序参数归一化：仅保留合法的 asc/desc，其余（含空值）返回 null，走下游默认排序，兼容旧客户端
     *
     * @param sort 前端传入的排序方向
     * @return 归一化后的排序方向，非法时返回 null
     */
    private String normalizeSort(String sort) {
        String trimmed = StrUtil.trim(sort);
        if ("asc".equalsIgnoreCase(trimmed)) {
            return "asc";
        }
        if ("desc".equalsIgnoreCase(trimmed)) {
            return "desc";
        }
        return null;
    }

    /**
     * 领取客户
     *
     * @param crmOpenPoolReqVo 入参
     * @return 结果
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "ids", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> receiveCustomer(CrmOpenPoolReceiveReqVo crmOpenPoolReqVo) {
        List<CrmCustomerBase> crmCustomerBases = getCrmCustomerBases(crmOpenPoolReqVo.getIds());

        if (crmCustomerBases.size() != crmOpenPoolReqVo.getIds().size()) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_ABNORMAL);
        }

        //校验
        List<String> unReceive = unReceiveCheck(crmCustomerBases);
        if (CollUtil.isNotEmpty(unReceive)) {
            return BaseResult.ofFailWithArgs(CustomerErrorCode.CUSTOMER_IS_PROHIBITED_FROM_RECEIVING, String.join(" , ", unReceive));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        //库容校验
        BaseResult<Object> result = crmStorageCapacityService.checkBatchCustomer(
                crmOpenPoolReqVo.getIds(), Collections.singletonList(user.getUserId()));
        if (Objects.nonNull(result)) {
            return result;
        }
        relatedOperation(crmCustomerBases, CollUtil.newArrayList(user));
        // 新增缓存数据
        crmStatOperationRecordService.insertBatch(crmOpenPoolReqVo.getIds(),
                Collections.singletonList(user.getUserId()), user.getOrgId(),
                user.getTenantId(), CustomerStatOperationRecordEnum.RECEIVE_CUSTOMER);
        // 更新档案完善率
        crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                crmOpenPoolReqVo.getIds(), CrmCompletionRateEnum.CUSTOMER_COLLECTING);
        // 更新客户释放时间
        crmFollowedUpCommonService.updateCalculatedTime(crmOpenPoolReqVo.getIds(),
                Collections.singletonList(user.getUserId()));
        return BaseResult.ofSuccess(crmCustomerBases.size());
    }

    /**
     * 获取客户信息
     *
     * @param ids 客户id
     * @return 客户信息
     */
    private List<CrmCustomerBase> getCrmCustomerBases(List<Long> ids) {
        List<CrmOpenPool> openPools = list(new LambdaQueryWrapper<CrmOpenPool>()
                .in(CrmOpenPool::getCustomerId, ids));
        List<Long> customerIds = openPools.stream().map(CrmOpenPool::getCustomerId).toList();
        if (CollUtil.isEmpty(customerIds)) {
            return CollUtil.newArrayList();
        }
        return crmCustomerBaseAppService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<CrmCustomerBase>()
                        .in(CrmCustomerBase::getCustomerId, customerIds)
                        .eq(CrmCustomerBase::getCustomerStatus, CustomerStatusEnum.PUBLIC.getValue()));
    }

    /**
     * 校验客户是否在可领取的范围之内
     *
     * @param crmCustomerBases 客户信息
     * @return 不可领取的时间
     */
    private List<String> unReceiveCheck(List<CrmCustomerBase> crmCustomerBases) {
        List<String> unReceive = new ArrayList<>(crmCustomerBases.size());
        SecurityUserInfo user = SecurityUtil.getUser();

        // 如果为0表示 可以随时领取客户
        int pickDay = crmChargeUserAppService.getPickDay(user.getOrgId(), user.getTenantId());
        if (pickDay == NumberConstants.ZERO) {
            return unReceive;
        }
        for (CrmCustomerBase crmCustomerBase : crmCustomerBases) {
            List<CrmChargeUser> crmChargeUsers = crmChargeUserAppService
                    .selectReleasedByCustomerId(crmCustomerBase.getCustomerId());
            Map<Long, Date> collect = crmChargeUsers.stream()
                    .filter(us -> Objects.nonNull(us.getReleaseDate()))
                    .collect(Collectors.toMap(CrmChargeUser::getUserId, CrmChargeUser::getReleaseDate));
            Date date = collect.get(user.getUserId());
            if (Objects.nonNull(date)) {
                int compare = DateUtil.compare(DateUtils.addDays(date, pickDay), new Date());
                if (compare > 0) {
                    unReceive.add(crmCustomerBase.getCustomerName());
                }
            }
        }
        return unReceive;
    }

    /**
     * @param crmCustomerBases 客户信息
     * @param users            分管人
     */
    public void relatedOperation(List<CrmCustomerBase> crmCustomerBases, List<SysUser> users) {
        List<Long> customerIds = crmCustomerBases.stream().map(CrmCustomerBase::getCustomerId)
                .filter(Objects::nonNull)
                .toList();
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }

        //将客户状态变为正常状态
        crmCustomerBaseAppService.update(new CrmCustomerBase(), new LambdaUpdateWrapper<CrmCustomerBase>()
                .in(CrmCustomerBase::getCustomerId, customerIds)
                .set(CrmCustomerBase::getCustomerStatus, CustomerStatusEnum.NORMAL.getValue())
        );

        //删除公海池表中该客户的数据
        baseMapper.delete(new LambdaQueryWrapper<CrmOpenPool>()
                .in(CrmOpenPool::getCustomerId, customerIds));

        List<Long> userIds = users.stream().map(SysUser::getUserId).toList();
        //在客户分管人中插入(更新)当前操作者的新数据
        crmChargeUserAppService.openPoolSetUpChargeUser(customerIds, userIds);
    }

    /**
     * 客户进入公海池操作
     *
     * @param customerId 客户id
     * @param reason     释放原因
     * @return 插入数据
     */
    public BaseResult<Integer> insert(Long customerId, String reason) {
        CrmOpenPool crmOpenPool = new CrmOpenPool();
        crmOpenPool.setCustomerId(customerId);
        crmOpenPool.setReason(reason);
        return BaseResult.ofSuccess(baseMapper.insert(crmOpenPool));
    }
}
