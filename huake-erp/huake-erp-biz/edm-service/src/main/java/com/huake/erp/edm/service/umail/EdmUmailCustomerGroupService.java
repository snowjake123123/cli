package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Validator;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.resp.CrmContactEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.edm.dao.umail.EdmUmailCustomerGroupMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCustomerGroupMemberMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCustomerGroupShareMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCustomerGroupStatMapper;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroup;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroupMember;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroupShare;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroupStat;
import com.huake.erp.model.edm.enums.umail.EdmUmailCustomerGroupTypeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCustomerSourceEnum;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailAdvancedConditionVo;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignRecipientSaveVo;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCluePageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerGroupMemberPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerGroupMemberSaveReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerGroupPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerGroupRelationSaveReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerGroupSaveReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerImportVo;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerPageByTaskReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerPageReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCustomerGroupDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCustomerGroupDownListVo;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCustomerGroupListResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCustomerGroupPageResp;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilterBuilder;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.data.elasticsearch.core.query.SourceFilter;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * UMail客群管理服务
 *
 * @author lwk
 * @since 2026-03-17
 */
@Slf4j
@Service
public class EdmUmailCustomerGroupService extends ServiceImpl<EdmUmailCustomerGroupMapper, EdmUmailCustomerGroup> {

    @Resource
    private EdmUmailCustomerGroupMemberMapper customerGroupMemberMapper;

    @Resource
    private EdmUmailCustomerGroupShareMapper groupShareMapper;

    @Resource
    private EdmUmailCustomerGroupStatMapper groupStatMapper;

    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    TransactionDefinition transactionDefinition;
    @Resource
    private DataSourceTransactionManager transactionManager;
    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource
    private ElasticSearchUtils elasticSearchUtils;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private SysUserService sysUserService;

    public EdmUmailCustomerGroupListResp getPage(EdmUmailCustomerGroupPageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        Page<EdmUmailCustomerGroupPageResp> edmUmailCustomerGroupPage = new Page<>(req.getPageNum(), req.getPageSize());
        // 查询列表
        Page<EdmUmailCustomerGroupPageResp> result = baseMapper.getPage(edmUmailCustomerGroupPage, req);
        List<EdmUmailCustomerGroupPageResp> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> groupIds = records.stream().map(EdmUmailCustomerGroupPageResp::getId).collect(Collectors.toList());
            // 填充共享人
            List<EdmUmailCustomerGroupShare> edmUmailCustomerGroupShares = groupShareMapper.selectList(
                    new LambdaQueryWrapper<EdmUmailCustomerGroupShare>().in(EdmUmailCustomerGroupShare::getGroupId, groupIds));
            Map<Long, List<Long>> shareMap = edmUmailCustomerGroupShares.stream()
                    .collect(Collectors.groupingBy(EdmUmailCustomerGroupShare::getGroupId, Collectors.mapping(EdmUmailCustomerGroupShare::getUserId, Collectors.toList())));
            Set<Long> userIds = edmUmailCustomerGroupShares.stream().map(EdmUmailCustomerGroupShare::getUserId).collect(Collectors.toSet());
            // 填充创建人、更新人
            userIds.addAll(records.stream().map(EdmUmailCustomerGroupPageResp::getCreateBy).collect(Collectors.toSet()));
            userIds.addAll(records.stream().map(EdmUmailCustomerGroupPageResp::getUpdateBy).collect(Collectors.toSet()));
            Map<Long, String> userIdNameMap = userQueryService.getUserIdNameMapByUserIds(Lists.newArrayList(userIds));
            for (EdmUmailCustomerGroupPageResp group : records) {
                group.setCreateName(userIdNameMap.get(group.getCreateBy()));
                group.setUpdateName(userIdNameMap.get(group.getUpdateBy()));
                List<Long> groupUserIds = shareMap.get(group.getId());
                if (CollUtil.isEmpty(groupUserIds)) {
                    continue;
                }
                group.setShareUserNames(groupUserIds.stream().map(userIdNameMap::get).distinct().collect(Collectors.toList()));
            }
        }
        EdmUmailCustomerGroupListResp edmUmailCustomerGroupListResp = new EdmUmailCustomerGroupListResp();
        edmUmailCustomerGroupListResp.setPage(result);
        // 从Redis读取统计更新时间
        String redisKey = String.format(CommonCachePrefix.UMAIL_CAMPAIGN_STAT_REFRESH,
                user.getTenantId(), user.getOrgId());
        Object refreshTime = RedisUtil.strGet(redisKey);
        if (refreshTime != null) {
            edmUmailCustomerGroupListResp.setStatRefreshTime(refreshTime.toString());
        }
        return edmUmailCustomerGroupListResp;
    }

    public BaseResult<Page<DownListVo>> funnelCreateBy(EdmUmailCustomerGroupPageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        Page<DownListVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelCreateBy(page, req));
    }

    public BaseResult<Page<DownListVo>> funnelUpdateBy(EdmUmailCustomerGroupPageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        Page<DownListVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelUpdateBy(page, req));
    }

    public BaseResult<Page<DownListVo>> funnelShareUser(EdmUmailCustomerGroupPageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        Page<DownListVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelShareUser(page, req));
    }

    public BaseResult<EdmUmailCustomerGroupDetailResp> getDetail(Long id) {
        EdmUmailCustomerGroup group = baseMapper.selectById(id);
        // 客群属于其它组织时按无数据处理，避免用其它组织的id查看客群
        if (Objects.isNull(group) || !Objects.equals(group.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(EdmUmailErrorCode.GROUP_NOT_EXIST);
        }

        EdmUmailCustomerGroupDetailResp resp = new EdmUmailCustomerGroupDetailResp();
        BeanUtils.copyProperties(group, resp);

        List<UserIdName> shareUserIds = getShareUserIds(id);
        resp.setShareUsers(shareUserIds);

        EdmUmailCustomerGroupStat stat = groupStatMapper.selectById(id);
        if (Objects.nonNull(stat)) {
            resp.setOpenCount(stat.getOpenCount());
            resp.setClickCount(stat.getClickCount());
            resp.setUnsubCount(stat.getUnsubCount());
            resp.setExceptionCount(stat.getExceptionCount());
        }
        // 如果是动态客群，需要加上动态筛选的人数
        if (Objects.equals(group.getType(), EdmUmailCustomerGroupTypeEnum.STATIC.getKey())) {
            List<EdmUmailCustomerGroupMember> allRelations = customerGroupMemberMapper.selectList(
                    new LambdaQueryWrapper<EdmUmailCustomerGroupMember>().eq(EdmUmailCustomerGroupMember::getGroupId, id));
            // 获取各来源统计
            Map<Integer, Integer> sourceCounts = allRelations.stream()
                    .collect(Collectors.groupingBy(EdmUmailCustomerGroupMember::getSource, Collectors.collectingAndThen(Collectors.counting(), Long::intValue)));
            resp.setSourceCounts(sourceCounts);
        }
        return BaseResult.ofSuccess(resp);
    }

    public EdmUmailCustomerGroup getDetailNoMember(Long id) {
        EdmUmailCustomerGroup group = baseMapper.selectById(id);
        if (Objects.isNull(group)) {
            throw new ServiceException(EdmUmailErrorCode.GROUP_NOT_EXIST);
        }
        return group;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmUmailCustomerGroup> insertGroup(EdmUmailCustomerGroupSaveReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();

        validateDynamicGroupLimit(req, user);
        validateStaticGroupLimit(req, user);

        // 新增客群
        EdmUmailCustomerGroup group = new EdmUmailCustomerGroup();
        group.setName(req.getName());
        group.setType(req.getType());
        group.setDescription(req.getDescription());
        group.setFilter(req.getFilter());
        group.setCreateBy(userId);
        Date now = new Date();
        group.setCreateTime(now);
        group.setUpdateBy(userId);
        group.setUpdateTime(now);
        group.setOrgId(user.getOrgId());
        group.setTenantId(user.getTenantId());
        baseMapper.insert(group);
        if (EdmUmailCustomerGroupTypeEnum.STATIC.getKey().equals(req.getType())) {
            int duplicateCount = saveStaticCustomerGroup(group.getId(), req, false);
            group.setDuplicateCount(duplicateCount);
        }
        if (CollUtil.isNotEmpty(req.getShareUserIds())) {
            saveShareUsers(group.getId(), req.getShareUserIds());
        }
        updateEmailNum(group, user);
        return BaseResult.ofSuccess(group);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmUmailCustomerGroup> updateGroup(EdmUmailCustomerGroupSaveReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        validateDynamicGroupLimit(req, user);
        validateStaticGroupLimit(req, user);
        EdmUmailCustomerGroup group = baseMapper.selectById(req.getId());
        if (Objects.isNull(group)) {
            return BaseResult.ofFail(EdmUmailErrorCode.GROUP_NOT_EXIST);
        }
        // 修改共享
        groupShareMapper.delete(new LambdaQueryWrapper<EdmUmailCustomerGroupShare>().eq(EdmUmailCustomerGroupShare::getGroupId, req.getId()));
        if (CollUtil.isNotEmpty(req.getShareUserIds())) {
            saveShareUsers(req.getId(), req.getShareUserIds());
        }
        if (EdmUmailCustomerGroupTypeEnum.STATIC.getKey().equals(req.getType())) {
            deleteCustomerGroupMemberForUpdate(req);
            int duplicateCount = saveStaticCustomerGroup(req.getId(), req, true);
            group.setDuplicateCount(duplicateCount);
        } else if (EdmUmailCustomerGroupTypeEnum.DYNAMIC.getKey().equals(req.getType())) {
            customerGroupMemberMapper.delete(new LambdaQueryWrapper<EdmUmailCustomerGroupMember>().eq(EdmUmailCustomerGroupMember::getGroupId, req.getId()));
            group.setDuplicateCount(0);
        }
        group.setName(req.getName());
        group.setType(req.getType());
        group.setDescription(req.getDescription());

        group.setFilter(req.getFilter());
        group.setUpdateBy(user.getUserId());
        group.setUpdateTime(new Date());

        int count = countEmails(group.getId());
        group.setEmailCount(count);
        baseMapper.updateById(group);
        return BaseResult.ofSuccess(group);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        customerGroupMemberMapper.delete(new LambdaQueryWrapper<EdmUmailCustomerGroupMember>().in(EdmUmailCustomerGroupMember::getGroupId, idList));
        groupShareMapper.delete(new LambdaQueryWrapper<EdmUmailCustomerGroupShare>().in(EdmUmailCustomerGroupShare::getGroupId, idList));
        groupStatMapper.deleteBatchIds(idList);
        baseMapper.deleteByIds(idList);
        return BaseResult.ofSuccess();
    }

    public Page<EdmUmailCustomerGroupMember> getMemberPage(EdmUmailCustomerGroupMemberPageReq req) {
        Long groupId = req.getGroupId();
        EdmUmailCustomerGroup group = baseMapper.selectById(groupId);
        if (Objects.isNull(group)) {
            throw new ServiceException(EdmUmailErrorCode.GROUP_NOT_EXIST);
        }
        Page<EdmUmailCustomerGroupMember> page = new Page<>(req.getPageNum(), req.getPageSize());
        return customerGroupMemberMapper.getGroupMemberList(page, req);
    }

    public List<EdmUmailCustomerGroupMember> getImportMemberList(EdmUmailCustomerGroupMemberPageReq req) {
        Long groupId = req.getGroupId();
        EdmUmailCustomerGroup group = baseMapper.selectById(groupId);
        if (Objects.isNull(group)) {
            throw new ServiceException(EdmUmailErrorCode.GROUP_NOT_EXIST);
        }
        Integer source = req.getSource();
        return customerGroupMemberMapper.getImportList(groupId, source);
    }

    /**
     * 客户分页筛选接口（新增客群时使用，改为异步提取返回进度）
     */
    public ImportProcess pageFilterCustomers(EdmUmailCustomerPageReq req) {
        if (CollUtil.isEmpty(req.getCustomerProfile()) && CollUtil.isEmpty(req.getContactProfile())
                && CollUtil.isEmpty(req.getFollowUpProfile()) && CollUtil.isEmpty(req.getInterestProfile()) && CollUtil.isEmpty(req.getDealProfile())) {
            ImportProcess emptyProcess = importProgressService.start();
            emptyProcess.setProcessWithResult(100.0, Lists.newArrayList());
            emptyProcess.setImportStatus(true);
            importProgressService.setProgress(emptyProcess);
            return emptyProcess;
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        ImportProcess process = importProgressService.start();
        Long taskId = process.getTaskId();
        String dataKey = RedisDataKeyEnum.UMAIL_CUSTOMER_GROUP_PAGE.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), taskId);

        process.setProcessWithResult(0.0, Lists.newArrayList());
        importProgressService.setProgress(process);
        String delKey = RedisDataKeyEnum.UMAIL_CUSTOMER_GROUP_PAGE.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId()).replaceAll(":\\{}$", "");
        RedisUtil.delByPattern(delKey, RedisUtil.LikeType.AFTER);

        threadPoolTaskExecutor.execute(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                asyncWashCustomerFilterData(req, user, dataKey, process);
            } catch (Exception e) {
                log.error("客户筛选异步处理异常", e);
                process.setProcessWithResult(100.0, Lists.newArrayList(ImportValidatorResult.error("处理异常：" + e.getMessage())));
                process.setImportStatus(false);
                importProgressService.setProgress(process);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });

        return process;
    }

    /**
     * 坐标分隔符
     */
    private static final String COORD_SEP = "||";

    private void asyncWashCustomerFilterData(EdmUmailCustomerPageReq req, SecurityUserInfo user, String dataKey, ImportProcess process) {
        Long targetMailType = null;
        if (CollUtil.isNotEmpty(req.getContactProfile())) {
            for (EdmUmailAdvancedConditionVo cond : req.getContactProfile()) {
                if ("mailType".equals(cond.getKey()) && CollUtil.isNotEmpty(cond.getValue())) {
                    targetMailType = Long.parseLong(cond.getValue().get(0).getId().toString());
                }
            }
        }
        boolean takeCommon = (targetMailType == null || targetMailType == 1L);
        boolean takeAlt = (targetMailType == null || targetMailType == 2L);
        Predicate<CrmContactEsVo> contactFilter = buildContactFilter(req.getContactProfile());

        BoolQueryBuilder boolQuery = buildAdvanceEsBoolQuery(req.getCustomerProfile(), req.getContactProfile(), user);
        int pageSize = 5000;
        int pageCount = 1;
        long totalWashed = 0;
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.EDM_CUSTOMER_INCLUDE_FIELDS).build();
        NativeSearchQueryBuilder builder = new NativeSearchQueryBuilder();
        NativeSearchQuery build = builder.withQuery(boolQuery).withSourceFilter(sourceFilter).withTrackTotalHits(Boolean.TRUE).build();
        while (true) {
            build.setPageable(PageRequest.of(pageCount - NumberConstants.ONE, pageSize));
            SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(build, CrmCustomerBaseEsVo.class, user.getOrgId());
            List<CrmCustomerBaseEsVo> records = searchHits.getSearchHits().stream().map(s -> s.getContent()).collect(Collectors.toList());

            if (CollUtil.isEmpty(records)) {
                break;
            }

            List<String> coordLines = new ArrayList<>();
            for (CrmCustomerBaseEsVo c : records) {
                if (CollUtil.isEmpty(c.getContacts())) {
                    continue;
                }
                for (CrmContactEsVo contact : c.getContacts()) {
                    if (contactFilter.test(contact)) {
                        if (takeCommon && StrUtil.isNotBlank(contact.getCommonMail()) && Validator.isEmail(contact.getCommonMail())) {
                            String line = nullSafe(c.getCustomerId())
                                    + COORD_SEP + nullSafe(contact.getContactName())
                                    + COORD_SEP + contact.getCommonMail()
                                    + COORD_SEP + EdmUmailCustomerSourceEnum.CUSTOMER.getKey()
                                    + COORD_SEP + nullSafe(c.getCustomerName())
                                    + COORD_SEP + nullSafe(c.getCustomerStatus())
                                    + COORD_SEP + nullSafe(c.getCountryName())
                                    + COORD_SEP + nullSafe(contact.getSex())
                                    + COORD_SEP + nullSafe(contact.getDuty())
                                    + COORD_SEP + "1";
                            coordLines.add(line);
                        }
                        if (takeAlt && StrUtil.isNotBlank(contact.getAlternativeMail()) && Validator.isEmail(contact.getAlternativeMail())) {
                            String line = nullSafe(c.getCustomerId())
                                    + COORD_SEP + nullSafe(contact.getContactName())
                                    + COORD_SEP + contact.getAlternativeMail()
                                    + COORD_SEP + EdmUmailCustomerSourceEnum.CUSTOMER.getKey()
                                    + COORD_SEP + nullSafe(c.getCustomerName())
                                    + COORD_SEP + nullSafe(c.getCustomerStatus())
                                    + COORD_SEP + nullSafe(c.getCountryName())
                                    + COORD_SEP + nullSafe(contact.getSex())
                                    + COORD_SEP + nullSafe(contact.getDuty())
                                    + COORD_SEP + "2";
                            coordLines.add(line);
                        }
                    }
                }
            }

            if (CollUtil.isNotEmpty(coordLines)) {
                RedisUtil.listRightPushAll(dataKey, coordLines);
                totalWashed += coordLines.size();
            }

            if (records.size() < pageSize) {
                break;
            }
            pageCount++;

            double ratio = (double) (pageCount * pageSize) / Math.max(searchHits.getTotalHits(), 1);
            if (ratio > 0.99) {
                ratio = 0.99;
            }
            process.setProcessWithResult(Math.round(ratio * 100), Lists.newArrayList());
            process.setTotalRows(totalWashed);
            importProgressService.setProgress(process);
        }
        RedisUtil.setExpireByKey(dataKey, RedisDataKeyEnum.UMAIL_CUSTOMER_GROUP_PAGE.getExpire());
        process.setTotalRows(totalWashed);
        importProgressService.endProgress(process);
    }

    private String nullSafe(Object val) {
        return val == null ? "" : val.toString();
    }

    public BaseResult<Page<EdmUmailCustomerGroupMember>> pageCustomersByTask(EdmUmailCustomerPageByTaskReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long taskId = req.getTaskId();
        if (taskId == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.GROUP_SELECT_FILTER_FAIL);
        }
        String dataKey = RedisDataKeyEnum.UMAIL_CUSTOMER_GROUP_PAGE.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), taskId);

        long listSize = RedisUtil.listSize(dataKey);
        long start = (req.getPageNum() - 1L) * req.getPageSize();
        long end = start + req.getPageSize() - 1;

        List<String> coordLines = RedisUtil.listRange(dataKey, start, end);
        List<EdmUmailCustomerGroupMember> list = new ArrayList<>();
        if (CollUtil.isNotEmpty(coordLines)) {
            for (String line : coordLines) {
                String[] parts = line.split("\\|\\|", -1);
                EdmUmailCustomerGroupMember member = new EdmUmailCustomerGroupMember();
                member.setDataId(StrUtil.isNotBlank(parts[0]) ? Long.valueOf(parts[0]) : null);
                member.setName(parts.length > 1 ? parts[1] : null);
                member.setMail(parts.length > 2 ? parts[2] : null);
                member.setSource(parts.length > 3 && StrUtil.isNotBlank(parts[3]) ? Integer.valueOf(parts[3]) : null);
                member.setDataName(parts.length > 4 ? parts[4] : null);
                member.setDataStatus(parts.length > 5 && Objects.nonNull(parts[5]) ? Integer.valueOf(parts[5]) : null);
                member.setCountry(parts.length > 6 ? parts[6] : null);
                member.setSex(parts.length > 7 ? parts[7] : null);
                member.setDuty(parts.length > 8 ? parts[8] : null);
                member.setMailType(parts.length > 9 && StrUtil.isNotBlank(parts[9]) ? Integer.valueOf(parts[9]) : null);
                list.add(member);
            }
        }

        Page<EdmUmailCustomerGroupMember> page = new Page<>(req.getPageNum(), req.getPageSize());
        page.setTotal(listSize);
        page.setRecords(list);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 线索分页筛选接口（新增客群时使用）
     * 使用 MyBatis-Plus + SQL 方式, 与客群/模板等分页一致
     */
    public Page<EdmUmailCustomerGroupMember> pageFilterClues(EdmUmailCluePageReq req) {
        if (CollUtil.isEmpty(req.getClueProfile())) {
            return new Page<>(req.getPageNum(), req.getPageSize());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        Page<EdmUmailCustomerGroupMember> page = new Page<>(req.getPageNum(), req.getPageSize());
        return baseMapper.getCluesPage(page, req);
    }

    private BoolQueryBuilder buildAdvanceEsBoolQuery(List<EdmUmailAdvancedConditionVo> customerProfile, List<EdmUmailAdvancedConditionVo> contactProfile, SecurityUserInfo user) {
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
        // 各分类独立构建查询条件
        buildCustomerProfileQuery(customerProfile, boolQuery);
        buildContactProfileQuery(contactProfile, boolQuery);
//        buildFollowUpProfileQuery(req.getFollowUpProfile(), boolQuery);
//        buildInterestProfileQuery(req.getInterestProfile(), boolQuery);
//        buildDealProfileQuery(req.getDealProfile(), boolQuery);
        // 固定条件：排除回收站
        boolQuery.filter(QueryBuilders.termQuery("recycleType", 0));
        boolQuery.filter(QueryBuilders.termQuery("orgId", user.getOrgId()));
        // 强加联系人的启用状态和邮箱非空限制（嵌套查询）
        BoolQueryBuilder contactBool = QueryBuilders.boolQuery();
        contactBool.must(QueryBuilders.termQuery("contacts.contactStatus", 0));
        BoolQueryBuilder mailBool = QueryBuilders.boolQuery()
                .should(QueryBuilders.wildcardQuery("contacts.commonMail", "*@*"))
                .should(QueryBuilders.wildcardQuery("contacts.alternativeMail", "*@*"));
        contactBool.must(mailBool);
        boolQuery.must(QueryBuilders.nestedQuery("contacts", contactBool, ScoreMode.None));
        // 默认条件：客户状态 私海+公海
        boolean isCustomerStatusCodition = customerProfile != null &&
                customerProfile.stream().anyMatch(condition -> condition.getKey().equals("customerStatus"));
        if (!isCustomerStatusCodition) {
            int[] customerStatus = {CustomerStatusEnum.NORMAL.getValue(), CustomerStatusEnum.PUBLIC.getValue()};
            boolQuery.filter(QueryBuilders.termsQuery("customerStatus", customerStatus));
        }
        return boolQuery;
    }

    private BoolQueryBuilder buildEsBoolQueryByCustomerIds(SecurityUserInfo user) {
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
        // 固定条件：排除回收站
        boolQuery.filter(QueryBuilders.termQuery("recycleType", 0));
        boolQuery.filter(QueryBuilders.termQuery("orgId", user.getOrgId()));
        // 强加联系人的启用状态和邮箱非空限制（嵌套查询）
        BoolQueryBuilder contactBool = QueryBuilders.boolQuery();
        contactBool.must(QueryBuilders.termQuery("contacts.contactStatus", 0));
        BoolQueryBuilder mailBool = QueryBuilders.boolQuery()
                .should(QueryBuilders.wildcardQuery("contacts.commonMail", "*@*"))
                .should(QueryBuilders.wildcardQuery("contacts.alternativeMail", "*@*"));
        contactBool.must(mailBool);
        boolQuery.must(QueryBuilders.nestedQuery("contacts", contactBool, ScoreMode.None));
        // 默认条件：客户状态 私海+公海
        int[] customerStatus = {CustomerStatusEnum.NORMAL.getValue(), CustomerStatusEnum.PUBLIC.getValue()};
        boolQuery.filter(QueryBuilders.termsQuery("customerStatus", customerStatus));
        return boolQuery;
    }

    /**
     * 客户画像查询
     * 支持 key: customerStatus, customerSource, customerLevel, starTags,
     * customerTypeName, businessTypeName, regionName, countryName, cityName, createTime
     */
    private void buildCustomerProfileQuery(List<EdmUmailAdvancedConditionVo> conditions, BoolQueryBuilder boolQuery) {
        if (CollUtil.isEmpty(conditions)) {
            return;
        }
        for (EdmUmailAdvancedConditionVo cond : conditions) {
            String key = cond.getKey();
            Integer condition = cond.getCondition();
            List<EdmUmailAdvancedConditionVo.AdvancedValue> value = cond.getValue();
            if (CollUtil.isEmpty(value)) {
                continue;
            }
            List<Long> ids = value.stream().map(EdmUmailAdvancedConditionVo.AdvancedValue::getId).collect(Collectors.toList());
            switch (key) {
                case "customerStatus" -> boolQuery.must(QueryBuilders.termsQuery("customerStatus", ids));
                case "dealStatus" -> boolQuery.must(QueryBuilders.termsQuery("dealStatus", ids));
                case "traceStatus" ->
                        buildContainOrNot("traceStatus", condition, value, EdmUmailAdvancedConditionVo.AdvancedValue::getId, boolQuery);
                case "customerSource" ->
                        buildContainOrNot("customerSourceName", condition, value, EdmUmailAdvancedConditionVo.AdvancedValue::getLabel, boolQuery);
                case "customerLevel" ->
                        buildContainOrNot("customerLevel", condition, value, EdmUmailAdvancedConditionVo.AdvancedValue::getId, boolQuery);
                case "customerStarLevel" ->
                        buildContainOrNot("starLevel", condition, value, EdmUmailAdvancedConditionVo.AdvancedValue::getId, boolQuery);
                case "customerType" ->
                        buildContainOrNot("customerType", condition, value, EdmUmailAdvancedConditionVo.AdvancedValue::getId, boolQuery);
                case "businessType" ->
                        buildContainOrNot("businessTypeName", condition, value, EdmUmailAdvancedConditionVo.AdvancedValue::getLabel, boolQuery);
                case "regionName" ->
                        buildContainOrNot("regionName", condition, value, EdmUmailAdvancedConditionVo.AdvancedValue::getLabel, boolQuery);
                case "countryName" ->
                        buildContainOrNot("countryName", condition, value, EdmUmailAdvancedConditionVo.AdvancedValue::getLabel, boolQuery);
                case "cityName" -> {
                    if (0 == condition) {
                        boolQuery.must(QueryBuilders.boolQuery()
                                .should(ElasticSearchParamUtil.queryLike("cityName", value.get(0).toString()))
                                .should(ElasticSearchParamUtil.queryLike("provinceName", value.get(0).toString()))
                                .should(ElasticSearchParamUtil.queryLike("businessAddress", value.get(0).toString())));
                    } else if (1 == condition) {
                        boolQuery.mustNot(QueryBuilders.boolQuery()
                                .should(ElasticSearchParamUtil.queryLike("cityName", value.get(0).toString()))
                                .should(ElasticSearchParamUtil.queryLike("provinceName", value.get(0).toString()))
                                .should(ElasticSearchParamUtil.queryLike("businessAddress", value.get(0).toString())));
                    }
                }
                case "customerTag" -> {
                    if (0 == condition) {
                        boolQuery.must(QueryBuilders.nestedQuery("customerTags", QueryBuilders.termsQuery("customerTags.customerTag", ids), ScoreMode.None));
                    } else if (1 == condition) {
                        boolQuery.mustNot(QueryBuilders.nestedQuery("customerTags", QueryBuilders.termsQuery("customerTags.customerTag", ids), ScoreMode.None));
                    }
                }
                case "createTime" -> {
                    List<Object> values = value.stream().map(EdmUmailAdvancedConditionVo.AdvancedValue::getLabel).collect(Collectors.toList());
                    ElasticSearchParamUtil.buildAdvanceTimeQuery("createTime", condition, values, boolQuery);
                }
                default -> throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
        }
    }

    /**
     * 联系人画像查询
     * 支持 key: hasEmail 等
     */
    private void buildContactProfileQuery(List<EdmUmailAdvancedConditionVo> conditions, BoolQueryBuilder boolQuery) {
        if (CollUtil.isEmpty(conditions)) {
            return;
        }

        Integer targetIsDefault = null;
        Long targetMailType = null;

        for (EdmUmailAdvancedConditionVo conditionVo : conditions) {
            String key = conditionVo.getKey();
            Integer condition = conditionVo.getCondition();
            List<EdmUmailAdvancedConditionVo.AdvancedValue> value = conditionVo.getValue();
            if (CollUtil.isEmpty(value)) {
                continue;
            }

            if ("isDefault".equals(key)) {
                targetIsDefault = Integer.parseInt(value.get(0).getLabel().toString());
                continue;
            }

            if ("mailType".equals(key)) {
                targetMailType = Long.parseLong(value.get(0).getId().toString());
                continue;
            }

            switch (key) {
                case "sex" -> {
                    List<Object> ids = value.stream().map(EdmUmailAdvancedConditionVo.AdvancedValue::getId).collect(Collectors.toList());
                    BoolQueryBuilder contactBool = QueryBuilders.boolQuery();
                    contactBool.must(QueryBuilders.termsQuery("contacts.sex", ids));
                    boolQuery.must(QueryBuilders.nestedQuery("contacts", contactBool, ScoreMode.None));
                }
                case "duty" -> {
                    // 前端传的职务是由逗号分隔的字符串，需要拆分后做 terms 查询
                    List<String> dutyValues = new ArrayList<>();
                    for (EdmUmailAdvancedConditionVo.AdvancedValue v : value) {
                        if (v.getLabel() != null && StrUtil.isNotBlank(v.getLabel().toString())) {
                            String labelStr = v.getLabel().toString();
                            for (String part : labelStr.split(",")) {
                                String trimmed = StrUtil.trim(part);
                                if (StrUtil.isNotBlank(trimmed)) {
                                    dutyValues.add(trimmed);
                                }
                            }
                        }
                    }
                    if (CollUtil.isNotEmpty(dutyValues)) {
                        BoolQueryBuilder contactBool = QueryBuilders.boolQuery();
                        contactBool.must(QueryBuilders.termsQuery("contacts.duty", dutyValues));
                        boolQuery.must(QueryBuilders.nestedQuery("contacts", contactBool, ScoreMode.None));
                    }
                }
                case "customerSource" -> {
                    List<Object> labels = value.stream().map(EdmUmailAdvancedConditionVo.AdvancedValue::getLabel).collect(Collectors.toList());
                    BoolQueryBuilder contactBool = QueryBuilders.boolQuery();
                    contactBool.must(QueryBuilders.termsQuery("contacts.customerSourceName", labels));
                    if (0 == condition) {
                        boolQuery.must(QueryBuilders.nestedQuery("contacts", contactBool, ScoreMode.None));
                    } else if (1 == condition) {
                        boolQuery.mustNot(QueryBuilders.nestedQuery("contacts", contactBool, ScoreMode.None));
                    }
                }
                case "starLevel" -> {
                    List<Object> ids = value.stream().map(v -> (Object) v.getId()).collect(Collectors.toList());
                    BoolQueryBuilder contactBool = QueryBuilders.boolQuery();
                    contactBool.must(QueryBuilders.termsQuery("contacts.starLevel", ids));
                    if (0 == condition) {
                        boolQuery.must(QueryBuilders.nestedQuery("contacts", contactBool, ScoreMode.None));
                    } else if (1 == condition) {
                        boolQuery.mustNot(QueryBuilders.nestedQuery("contacts", contactBool, ScoreMode.None));
                    }
                }
                case "createTime" -> {
                    List<Object> values = value.stream().map(EdmUmailAdvancedConditionVo.AdvancedValue::getLabel).collect(Collectors.toList());
                    BoolQueryBuilder contactBool = QueryBuilders.boolQuery();
                    ElasticSearchParamUtil.buildAdvanceTimeQuery("contacts.createTime", condition, values, contactBool);
                    boolQuery.must(QueryBuilders.nestedQuery("contacts", contactBool, ScoreMode.None));
                }
                default -> log.error("联系人画像未知筛选key: {}", key);
            }
        }

        if (targetIsDefault != null || targetMailType != null) {
            BoolQueryBuilder contactBool = QueryBuilders.boolQuery();
            if (targetIsDefault != null) {
                contactBool.must(QueryBuilders.termQuery("contacts.isDefault", targetIsDefault));
            }
            if (targetMailType != null) {
                if (targetMailType == 1L) {
                    contactBool.must(QueryBuilders.existsQuery("contacts.commonMail"));
                } else if (targetMailType == 2L) {
                    contactBool.must(QueryBuilders.existsQuery("contacts.alternativeMail"));
                }
            }
            boolQuery.must(QueryBuilders.nestedQuery("contacts", contactBool, ScoreMode.None));
        }
    }

    /**
     * 客户跟进查询
     * 支持 key: traceStatus, chargeUser, contactTime 等
     */
    private void buildFollowUpProfileQuery(List<EdmUmailAdvancedConditionVo> conditions, BoolQueryBuilder boolQuery) {
        if (CollUtil.isEmpty(conditions)) {
            return;
        }
        for (EdmUmailAdvancedConditionVo cond : conditions) {
            String key = cond.getKey();
            Integer condition = cond.getCondition();
            List<EdmUmailAdvancedConditionVo.AdvancedValue> value = cond.getValue();
            if (CollUtil.isEmpty(value)) {
                continue;
            }
            switch (key) {
//                case "traceStatus" -> buildContainOrNot("traceStatus", condition, value, boolQuery);
                case "chargeUser" -> {
                    if (0 == condition) {
                        boolQuery.must(QueryBuilders.nestedQuery("chargeUsers", QueryBuilders.termsQuery("chargeUsers.userId", value), ScoreMode.None));
                    } else if (1 == condition) {
                        boolQuery.mustNot(QueryBuilders.nestedQuery("chargeUsers", QueryBuilders.termsQuery("chargeUsers.userId", value), ScoreMode.None));
                    }
                }
//                case "contactTime" -> ElasticSearchParamUtil.buildAdvanceContactTimeQuery(condition, value, boolQuery);
                default -> log.warn("客户跟进未知筛选key: {}", key);
            }
        }
    }

    /**
     * 兴趣偏好查询
     * 支持 key: focusProduct, mainIndustrys
     */
    private void buildInterestProfileQuery(List<EdmUmailAdvancedConditionVo> conditions, BoolQueryBuilder boolQuery) {
        if (CollUtil.isEmpty(conditions)) {
            return;
        }
        for (EdmUmailAdvancedConditionVo cond : conditions) {
            String key = cond.getKey();
            Integer condition = cond.getCondition();
            List<EdmUmailAdvancedConditionVo.AdvancedValue> value = cond.getValue();
            if (CollUtil.isEmpty(value)) {
                continue;
            }
            switch (key) {
                case "focusProduct" -> {
                    if (0 == condition) {
                        boolQuery.must(QueryBuilders.boolQuery()
                                .should(ElasticSearchParamUtil.queryLike("focusProduct", value.get(0).toString()))
                                .should(ElasticSearchParamUtil.queryLike("companyProfile", value.get(0).toString()))
                                .should(ElasticSearchParamUtil.queryLike("businessScope", value.get(0).toString())));
                    } else if (1 == condition) {
                        boolQuery.mustNot(QueryBuilders.boolQuery()
                                .should(ElasticSearchParamUtil.queryLike("focusProduct", value.get(0).toString()))
                                .should(ElasticSearchParamUtil.queryLike("companyProfile", value.get(0).toString()))
                                .should(ElasticSearchParamUtil.queryLike("businessScope", value.get(0).toString())));
                    }
                }
                case "mainIndustrys" -> {
                    if (0 == condition) {
                        boolQuery.must(QueryBuilders.boolQuery()
                                .should(QueryBuilders.nestedQuery("mainIndustrys", QueryBuilders.termsQuery("mainIndustrys.name", value), ScoreMode.None))
                                .should(ElasticSearchParamUtil.queryLike("companyProfile", value.get(0).toString()))
                                .should(ElasticSearchParamUtil.queryLike("businessScope", value.get(0).toString())));
                    } else if (1 == condition) {
                        boolQuery.mustNot(QueryBuilders.boolQuery()
                                .should(QueryBuilders.nestedQuery("mainIndustrys", QueryBuilders.termsQuery("mainIndustrys.name", value), ScoreMode.None))
                                .should(ElasticSearchParamUtil.queryLike("companyProfile", value.get(0).toString()))
                                .should(ElasticSearchParamUtil.queryLike("businessScope", value.get(0).toString())));
                    }
                }
                default -> log.warn("兴趣偏好未知筛选key: {}", key);
            }
        }
    }

    /**
     * 交易行为查询
     * 支持 key: dealStatus 等
     */
    private void buildDealProfileQuery(List<EdmUmailAdvancedConditionVo> conditions, BoolQueryBuilder boolQuery) {
        if (CollUtil.isEmpty(conditions)) {
            return;
        }
        for (EdmUmailAdvancedConditionVo cond : conditions) {
            String key = cond.getKey();
            List<EdmUmailAdvancedConditionVo.AdvancedValue> value = cond.getValue();
            if (CollUtil.isEmpty(value)) {
                continue;
            }
            switch (key) {
                case "dealStatus" -> boolQuery.filter(QueryBuilders.termsQuery("dealStatus", value));
                default -> log.warn("交易行为未知筛选key: {}", key);
            }
        }
    }

    /**
     * 通用包含/不包含条件构建
     */
    private void buildContainOrNot(String esField, Integer condition, List<EdmUmailAdvancedConditionVo.AdvancedValue> value,
                                   Function<EdmUmailAdvancedConditionVo.AdvancedValue, Object> currencyFunc, BoolQueryBuilder boolQuery) {
        List<Object> valueList = value.stream().map(currencyFunc::apply).toList();
        if (0 == condition) {
            boolQuery.must(QueryBuilders.termsQuery(esField, valueList));
        } else if (1 == condition) {
            boolQuery.mustNot(QueryBuilders.termsQuery(esField, valueList));
        }
    }

    /**
     * 根据联系人画像条件构建代码级二次过滤器。
     * 因 ES nested query 只能判断"客户是否包含满足条件的联系人"，
     * 而实际遍历联系人时需逐个过滤，所以须在代码层重新校验。
     */
    private Predicate<CrmContactEsVo> buildContactFilter(List<EdmUmailAdvancedConditionVo> contactProfile) {
        // 基线条件：只取启用的联系人（contactStatus == 0）
        Predicate<CrmContactEsVo> filter = contact ->
                contact.getContactStatus() != null && contact.getContactStatus() == 0;
        if (CollUtil.isEmpty(contactProfile)) {
            return filter;
        }
        for (EdmUmailAdvancedConditionVo cond : contactProfile) {
            String key = cond.getKey();
            Integer condition = cond.getCondition();
            List<EdmUmailAdvancedConditionVo.AdvancedValue> value = cond.getValue();
            if (CollUtil.isEmpty(value)) {
                continue;
            }
            switch (key) {
                case "sex" -> {
                    Set<String> sexValues = value.stream()
                            .map(v -> String.valueOf(v.getId()))
                            .collect(Collectors.toSet());
                    filter = filter.and(contact ->
                            StrUtil.isNotBlank(contact.getSex()) && sexValues.contains(contact.getSex()));
                }
                case "duty" -> {
                    Set<String> dutyValues = new HashSet<>();
                    for (EdmUmailAdvancedConditionVo.AdvancedValue v : value) {
                        if (v.getLabel() != null && StrUtil.isNotBlank(v.getLabel().toString())) {
                            for (String part : v.getLabel().toString().split(",")) {
                                String trimmed = StrUtil.trim(part);
                                if (StrUtil.isNotBlank(trimmed)) {
                                    dutyValues.add(trimmed);
                                }
                            }
                        }
                    }
                    if (CollUtil.isNotEmpty(dutyValues)) {
                        Set<String> finalDutyValues = dutyValues;
                        filter = filter.and(contact ->
                                StrUtil.isNotBlank(contact.getDuty()) && finalDutyValues.contains(contact.getDuty()));
                    }
                }
                case "customerSource" -> {
                    Set<String> sourceLabels = value.stream()
                            .map(v -> v.getLabel() != null ? v.getLabel().toString() : "")
                            .collect(Collectors.toSet());
                    if (condition == null || condition == 0) {
                        filter = filter.and(contact ->
                                StrUtil.isNotBlank(contact.getCustomerSourceName())
                                        && sourceLabels.contains(contact.getCustomerSourceName()));
                    } else if (condition == 1) {
                        filter = filter.and(contact ->
                                StrUtil.isBlank(contact.getCustomerSourceName())
                                        || !sourceLabels.contains(contact.getCustomerSourceName()));
                    }
                }
                case "starLevel" -> {
                    Set<Long> starIds = value.stream()
                            .map(EdmUmailAdvancedConditionVo.AdvancedValue::getId)
                            .collect(Collectors.toSet());
                    if (condition == null || condition == 0) {
                        filter = filter.and(contact ->
                                contact.getStarLevel() != null
                                        && starIds.contains(contact.getStarLevel().longValue()));
                    } else if (1 == condition) {
                        filter = filter.and(contact ->
                                contact.getStarLevel() == null
                                        || !starIds.contains(contact.getStarLevel().longValue()));
                    }
                }
                case "isDefault" -> {
                    int targetIsDefault = Integer.parseInt(value.get(0).getLabel().toString());
                    filter = filter.and(contact ->
                            contact.getIsDefault() != null
                                    && contact.getIsDefault() == targetIsDefault);
                }
                case "createTime" -> {
                    List<Object> timeValues = value.stream()
                            .map(EdmUmailAdvancedConditionVo.AdvancedValue::getLabel)
                            .collect(Collectors.toList());
                    filter = filter.and(buildContactCreateTimeFilter(condition, timeValues));
                }
                default -> { /* mailType 等其他 key 在后续逻辑单独处理，不需要二次过滤 */ }
            }
        }
        return filter;
    }

    /**
     * 联系人创建时间的代码级二次过滤
     * 条件：2-介于，3-小于，4-大于，5-小于等于，6-大于等于
     */
    private Predicate<CrmContactEsVo> buildContactCreateTimeFilter(Integer condition, List<Object> timeValues) {
        if (condition == null || CollUtil.isEmpty(timeValues)) {
            return contact -> true;
        }
        try {
            switch (condition) {
                case 2 -> {
                    // 介于
                    Date start = DateUtil.beginOfDay(DateUtil.parse(timeValues.get(0).toString()));
                    Date end = DateUtil.endOfDay(DateUtil.parse(timeValues.get(1).toString()));
                    return contact -> contact.getCreateTime() != null
                            && DateUtil.isIn(contact.getCreateTime(), start, end);
                }
                case 3 -> {
                    // 小于
                    Date target = DateUtil.beginOfDay(DateUtil.parse(timeValues.get(0).toString()));
                    return contact -> contact.getCreateTime() != null
                            && contact.getCreateTime().before(target);
                }
                case 4 -> {
                    // 大于
                    Date target = DateUtil.endOfDay(DateUtil.parse(timeValues.get(0).toString()));
                    return contact -> contact.getCreateTime() != null
                            && contact.getCreateTime().after(target);
                }
                case 5 -> {
                    // 小于等于
                    Date target = DateUtil.endOfDay(DateUtil.parse(timeValues.get(0).toString()));
                    return contact -> contact.getCreateTime() != null
                            && !contact.getCreateTime().after(target);
                }
                case 6 -> {
                    // 大于等于
                    Date target = DateUtil.beginOfDay(DateUtil.parse(timeValues.get(0).toString()));
                    return contact -> contact.getCreateTime() != null
                            && !contact.getCreateTime().before(target);
                }
                default -> {
                    log.warn("联系人创建时间未知条件类型: {}", condition);
                    return contact -> true;
                }
            }
        } catch (Exception e) {
            log.error("联系人创建时间条件解析失败, values={}", timeValues, e);
            return contact -> true;
        }
    }

    public BaseResult<Page<?>> getStatPage(Long groupId, String statType) {
        // TODO: 实现打开/点击等明细的分页查询
        return BaseResult.ofSuccess(new Page<>());
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> importEmails(MultipartFile file) {
        ImportProcess importProcess = importProgressService.start();
        List<ImportValidatorResult> irList = new ArrayList<>();
        List<EdmUmailCustomerImportVo> dataList;
        try {
            dataList = readCustomerInfosFromExcel(file);
        } catch (ServiceException | IOException e) {
            log.error("Excel文件读取失败");
            return BaseResult.ofFail(EdmUmailErrorCode.IMPORT_EXCEL_ERROR);
        }
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(EdmUmailErrorCode.GROUP_IMPORT_FILE_EMPTY);
        }
        if (dataList.size() > NumberConstants.FIFTY_THOUSAND) {
            return BaseResult.ofFail(EdmUmailErrorCode.GROUP_MEMBER_LIMIT_EXCEEDED);
        }
        importProcess.setProcessWithResult(10, Lists.newArrayList());
        importProgressService.setProgress(importProcess);
        SecurityUserInfo user = SecurityUtil.getUser();
        // 加锁
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), "edm", user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        //拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    doImportEdmUmailCustomer(dataList, importProcess, irList, user, importMessageMap);
                    importProcess.setImportStatus(true);
                    importProcess.setProgress(100.0);
                    importProgressService.setProgress(importProcess);
                    transactionManager.commit(status);
                } catch (ServiceException e) {
                    log.error("客群导入失败", e);
                    transactionManager.rollback(status);
                } finally {
                    HuakeSecurityContextHolder.clearContext();
                    RedisUtil.unlock(processKey, 1);
                    importProgressService.endProgress(importProcess);
                }
            });
        } else {
            //没有拿到锁就返回
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> share(Long groupId, List<Long> userIds) {
        EdmUmailCustomerGroup group = baseMapper.selectById(groupId);
        if (Objects.isNull(group)) {
            return BaseResult.ofFail(EdmUmailErrorCode.GROUP_NOT_EXIST);
        }

        groupShareMapper.delete(new LambdaQueryWrapper<EdmUmailCustomerGroupShare>().eq(EdmUmailCustomerGroupShare::getGroupId, groupId));

        if (CollUtil.isNotEmpty(userIds)) {
            saveShareUsers(groupId, userIds);
        }

        return BaseResult.ofSuccess();
    }

    public List<String> getEmailsByGroup(Long groupId) {
        LambdaQueryWrapper<EdmUmailCustomerGroupMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EdmUmailCustomerGroupMember::getGroupId, groupId).select(EdmUmailCustomerGroupMember::getMail);

        List<EdmUmailCustomerGroupMember> relations = customerGroupMemberMapper.selectList(wrapper);
        return relations.stream().map(EdmUmailCustomerGroupMember::getMail).collect(Collectors.toList());
    }

    public int countEmails(Long groupId) {
        Long count = customerGroupMemberMapper.selectCount(new LambdaQueryWrapper<EdmUmailCustomerGroupMember>().eq(EdmUmailCustomerGroupMember::getGroupId, groupId));
        return count != null ? count.intValue() : 0;
    }

    private void updateEmailNum(EdmUmailCustomerGroup group, SecurityUserInfo user) {
        int count = countEmails(group.getId());
        group.setEmailCount(count);
        group.setUpdateBy(user.getUserId());
        group.setUpdateTime(new Date());
        baseMapper.updateById(group);
    }

    private List<UserIdName> getShareUserIds(Long groupId) {
        LambdaQueryWrapper<EdmUmailCustomerGroupShare> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EdmUmailCustomerGroupShare::getGroupId, groupId);
        List<EdmUmailCustomerGroupShare> shares = groupShareMapper.selectList(wrapper);
        if (CollUtil.isEmpty(shares)) {
            return Collections.emptyList();
        }
        Set<Long> userIds = shares.stream().map(EdmUmailCustomerGroupShare::getUserId).collect(Collectors.toSet());
        Set<UserIdName> userIdNames = sysUserService.listIdNameByUserIds(userIds);
        return new ArrayList<>(userIdNames);
    }

    private void saveShareUsers(Long groupId, List<Long> userIds) {
        for (Long userId : userIds) {
            EdmUmailCustomerGroupShare share = new EdmUmailCustomerGroupShare();
            share.setGroupId(groupId);
            share.setUserId(userId);
            groupShareMapper.insert(share);
        }
    }

    private static List<EdmUmailCustomerImportVo> readCustomerInfosFromExcel(MultipartFile file) throws IOException {
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(EdmUmailCustomerImportVo.class);
        importVo.setDataRowIndex(3);
        importVo.setHeadRowIndex(3);
        importVo.setFileName(file.getOriginalFilename());
        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(file.getInputStream());
        InputStream inputStream = new ByteArrayInputStream(bos.toByteArray());
        return ExcelImportUtil.read(inputStream, importVo);
    }

    public void doImportEdmUmailCustomer(List<EdmUmailCustomerImportVo> dataList, ImportProcess importProcess,
                                         List<ImportValidatorResult> irList, SecurityUserInfo user, Map<String, String> importI18nMessageMap) {
        Long tenantId = user.getTenantId();
        List<EdmUmailCustomerGroupMember> relations = new ArrayList<>();
        Map<String, EdmUmailCustomerImportVo> validEmails = new HashMap<>();
        boolean hasError = false;

        for (EdmUmailCustomerImportVo rawRow : dataList) {
            Integer rowIndex = rawRow.getRowIndex();
            String email = rawRow.getEmail();
            if (StrUtil.isBlank(email)) {
                ImportValidatorResult result = ImportValidatorResult.error(importI18nMessageMap.get(ImportConstants.EDM_EMAIL_NOT_BE_NULL), rowIndex);
                irList.add(result);
                hasError = true;
                continue;
            }
            email = email.trim().toLowerCase();
            if (!Validator.isEmail(email)) {
                ImportValidatorResult result = ImportValidatorResult.error(importI18nMessageMap.get(ImportConstants.EDM_EMAIL_INVALID), rowIndex);
                irList.add(result);
                hasError = true;
                continue;
            }

            // 判断文件内部是否重复，去重逻辑保留数据最全的数据
            if (validEmails.containsKey(email)) {
                EdmUmailCustomerImportVo oldCustomerImportVo = validEmails.get(email);
                int newNullCount = getImportVoNullCount(rawRow);
                int oldNullCount = getImportVoNullCount(oldCustomerImportVo);
                if (newNullCount >= oldNullCount) {
                    continue;
                }
            }
            validEmails.put(email, rawRow);
        }

        if (hasError) {
            importProcess.setImportResultList(irList);
            throw new ServiceException(EdmUmailErrorCode.GROUP_IMPORT_FAIL);
        }
        importProcess.setProcessWithResult(20, Lists.newArrayList());
        importProgressService.setProgress(importProcess);
        for (EdmUmailCustomerImportVo rawRow : validEmails.values()) {
            EdmUmailCustomerGroupMember relation = new EdmUmailCustomerGroupMember();
            relation.setMail(rawRow.getEmail().trim());
            relation.setName(StrUtil.isNotBlank(rawRow.getName()) ? rawRow.getName().trim() : null);
            relation.setSex(StrUtil.isNotBlank(rawRow.getSex()) ? rawRow.getSex().trim() : null);
            relation.setDuty(StrUtil.isNotBlank(rawRow.getDuty()) ? rawRow.getDuty().trim() : null);
            relation.setCountry(StrUtil.isNotBlank(rawRow.getCountry()) ? rawRow.getCountry().trim() : null);
            relation.setSource(EdmUmailCustomerSourceEnum.IMPORT.getKey());
            relation.setCreateTime(new Date());
            relation.setTenantId(tenantId);
            relations.add(relation);
        }
        importProcess.setProcessWithResult(50, Lists.newArrayList());
        importProgressService.setProgress(importProcess);
        // 执行方法
        irList.add(ImportValidatorResult.normal(importI18nMessageMap.get(ImportConstants.DETECTING_MSG), relations.size()));
        irList.add(ImportValidatorResult.normal(importI18nMessageMap.get(ImportConstants.ANALYZING)));
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("edmUmailCustomer", relations);
        importProcess.setParsedData(jsonObject);
        importProcess.setProcessWithResult(85, irList);
        importProgressService.setProgress(importProcess);
    }

    private int getImportVoNullCount(EdmUmailCustomerImportVo vo) {
        int count = 0;
        if (StrUtil.isBlank(vo.getName())) {
            count++;
        }
        if (StrUtil.isBlank(vo.getSex())) {
            count++;
        }
        if (StrUtil.isBlank(vo.getDuty())) {
            count++;
        }
        if (StrUtil.isBlank(vo.getCountry())) {
            count++;
        }
        return count;
    }

    public int saveStaticCustomerGroup(Long groupId, EdmUmailCustomerGroupSaveReq customerGroupSaveReq, boolean isUpdate) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<EdmUmailCustomerGroupMember> memberList = getGroupMemberListByGroupId(customerGroupSaveReq, user, isUpdate);
        if (CollUtil.isEmpty(memberList)) {
            throw new ServiceException(EdmUmailErrorCode.GROUP_IS_EMPTY);
        }
        int totalSize = memberList.size();
        Map<String, EdmUmailCustomerGroupMember> deduplicateMap = repeatEdmUmailCustomerGroupMemberMap(memberList);

        List<EdmUmailCustomerGroupMember> finalMembers = new ArrayList<>(deduplicateMap.values());
        if (finalMembers.size() > 50000) {
            throw new ServiceException(EdmUmailErrorCode.GROUP_MEMBER_LIMIT_EXCEEDED);
        }
        int duplicateCount = totalSize - finalMembers.size();

        boolean customerReFilter = customerGroupSaveReq.getCustomerMembers() != null && Boolean.TRUE.equals(customerGroupSaveReq.getCustomerMembers().getReFilter());
        boolean clueReFilter = customerGroupSaveReq.getClueMembers() != null && Boolean.TRUE.equals(customerGroupSaveReq.getClueMembers().getReFilter());

        List<EdmUmailCustomerGroupMember> toInsert = finalMembers;
        if (isUpdate) {
            toInsert = finalMembers.stream().filter(m -> {
                if (m.getSource().equals(EdmUmailCustomerSourceEnum.CUSTOMER.getKey()) && !customerReFilter) {
                    return false;
                }
                if (m.getSource().equals(EdmUmailCustomerSourceEnum.CLUE.getKey()) && !clueReFilter) {
                    return false;
                }
                return true;
            }).collect(Collectors.toList());
        }

        // 分批次插入，每批5000个
        if (CollUtil.isNotEmpty(toInsert)) {
            for (EdmUmailCustomerGroupMember member : toInsert) {
                member.setGroupId(groupId);
            }
            customerGroupMemberMapper.insert(toInsert, 5000);
        }
        return duplicateCount;
    }

    public Map<String, EdmUmailCustomerGroupMember> repeatEdmUmailCustomerGroupMemberMap(List<EdmUmailCustomerGroupMember> memberList) {
        // 先对所有邮箱做清理：去掉前后空格并且忽略大小写，避免因为大小写或空字符去重失败
        memberList.forEach(m -> {
            if (StrUtil.isNotBlank(m.getMail())) {
                m.setMail(m.getMail().trim().toLowerCase());
            }
        });

        // 去重逻辑: 客户1 > 线索2 > 新增3 > 导入4
        Map<String, EdmUmailCustomerGroupMember> deduplicateMap = memberList.stream()
                .filter(m -> StrUtil.isNotBlank(m.getMail()))
                .collect(Collectors.toMap(
                        EdmUmailCustomerGroupMember::getMail,
                        Function.identity(),
                        (v1, v2) -> v1.getSource().compareTo(v2.getSource()) <= 0 ? v1 : v2
                ));
        return deduplicateMap;
    }

    private List<EdmUmailCustomerGroupMember> fetchCustomersForStaticGroup(EdmUmailCampaignRecipientSaveVo req, SecurityUserInfo user, boolean isUpdate) {
        List<EdmUmailCustomerGroupMember> list = new ArrayList<>();
        if (req.getCustomerMembers() == null) {
            return list;
        }

        EdmUmailCustomerGroupMemberSaveReq creq = req.getCustomerMembers();
        if (isUpdate && Boolean.FALSE.equals(creq.getReFilter())) {
            if (req instanceof EdmUmailCustomerGroupSaveReq) {
                Long groupId = ((EdmUmailCustomerGroupSaveReq) req).getId();
                return customerGroupMemberMapper.selectList(new LambdaQueryWrapper<EdmUmailCustomerGroupMember>()
                        .eq(EdmUmailCustomerGroupMember::getGroupId, groupId)
                        .eq(EdmUmailCustomerGroupMember::getSource, EdmUmailCustomerSourceEnum.CUSTOMER.getKey()));
            } else {
                return list;
            }
        }

        Set<String> excludeConfigs = new HashSet<>();
        Set<String> selectedConfigs = new HashSet<>();

        // 提取联系人筛选条件：邮箱类型
        Long targetMailType = null;
        if (CollUtil.isNotEmpty(req.getContactProfile())) {
            for (EdmUmailAdvancedConditionVo cond : req.getContactProfile()) {
                if ("mailType".equals(cond.getKey()) && CollUtil.isNotEmpty(cond.getValue())) {
                    targetMailType = Long.parseLong(cond.getValue().get(0).getId().toString());
                }
            }
        }
        boolean isSelectAll = Boolean.TRUE.equals(creq.getSelectAll());
        // 第 1 步：通过 ES 分批获取客户 + 联系人数据
        List<CrmCustomerBaseEsVo> allCustomers = new ArrayList<>();

        if (isSelectAll) {
            // 【全选】收集排除项
            if (CollUtil.isNotEmpty(creq.getExcludeDatas())) {
                creq.getExcludeDatas().forEach(item -> excludeConfigs.add(item.getDataId() + ":" + item.getMail()));
            }
            // 按筛选条件查 ES，分批取全量
            BoolQueryBuilder boolQuery = buildAdvanceEsBoolQuery(req.getCustomerProfile(), req.getContactProfile(), user);
            SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.EDM_CUSTOMER_INCLUDE_FIELDS).build();
            NativeSearchQuery build = new NativeSearchQueryBuilder()
                    .withQuery(boolQuery).withSourceFilter(sourceFilter).withTrackTotalHits(Boolean.TRUE).build();
            int pageSize = 5000;
            int pageCount = 1;
            while (true) {
                List<CrmCustomerBaseEsVo> records = getCrmCustomerBaseEsVos(user, build, pageCount, pageSize);
                if (CollUtil.isEmpty(records)) {
                    break;
                }
                allCustomers.addAll(records);
                pageCount++;
                if (records.size() < pageSize) {
                    break;
                }
            }
        } else {
            // 【非全选】收集选中项
            if (CollUtil.isEmpty(creq.getDatas())) {
                return list;
            }
            creq.getDatas().forEach(item -> selectedConfigs.add(item.getDataId() + ":" + item.getMail()));
            List<Long> frontendIds = creq.getDatas().stream()
                    .map(EdmUmailCustomerGroupMember::getDataId).distinct().collect(Collectors.toList());

            // 按 ID 分批查 ES（每批 100 个 ID），验证数据有效性并获取联系人
            List<List<Long>> idPartitions = Lists.partition(frontendIds, 100);
            for (List<Long> batch : idPartitions) {
                BoolQueryBuilder boolQuery = buildEsBoolQueryByCustomerIds(user);
                boolQuery.filter(QueryBuilders.termsQuery("customerId", batch));
                SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.EDM_CUSTOMER_INCLUDE_FIELDS).build();
                NativeSearchQuery build = new NativeSearchQueryBuilder()
                        .withQuery(boolQuery).withSourceFilter(sourceFilter).withTrackTotalHits(Boolean.TRUE).build();
                int pageSize = 5000;
                int pageCount = 1;
                while (true) {
                    List<CrmCustomerBaseEsVo> records = getCrmCustomerBaseEsVos(user, build, pageCount, pageSize);
                    if (CollUtil.isEmpty(records)) {
                        break;
                    }
                    allCustomers.addAll(records);
                    pageCount++;
                    if (records.size() < pageSize) {
                        break;
                    }
                }
            }
        }

        if (CollUtil.isEmpty(allCustomers)) {
            return list;
        }

        // 第 2 步：从 ES 结果中提取联系人，组装 Member
        Predicate<CrmContactEsVo> contactFilter = buildContactFilter(req.getContactProfile());

        for (CrmCustomerBaseEsVo customer : allCustomers) {
            Long cid = customer.getCustomerId();
            List<CrmContactEsVo> contacts = customer.getContacts();
            if (CollUtil.isEmpty(contacts)) {
                continue;
            }
            for (CrmContactEsVo contact : contacts) {
                // 联系人画像条件的代码级二次筛选（含 contactStatus 启用状态校验）
                if (!contactFilter.test(contact)) {
                    continue;
                }

                boolean takeCommon = (targetMailType == null || targetMailType == 1L);
                boolean takeAlt = (targetMailType == null || targetMailType == 2L);

                if (takeCommon && StrUtil.isNotBlank(contact.getCommonMail()) && Validator.isEmail(contact.getCommonMail())) {
                    String mail = contact.getCommonMail();
                    boolean keep = isSelectAll
                            ? !excludeConfigs.contains(cid + ":" + mail)
                            : selectedConfigs.contains(cid + ":" + mail);
                    if (keep) {
                        list.add(new EdmUmailCustomerGroupMember(IdWorker.getId(), null, customer.getCustomerId(),
                                EdmUmailCustomerSourceEnum.CUSTOMER.getKey(), mail, contact.getContactName(), contact.getSex(),
                                contact.getDuty(), customer.getCountryName(), customer.getCustomerName(), customer.getCustomerStatus(),
                                1, new Date(), user.getTenantId()));
                    }
                }
                if (takeAlt && StrUtil.isNotBlank(contact.getAlternativeMail()) && Validator.isEmail(contact.getAlternativeMail())) {
                    String mail = contact.getAlternativeMail();
                    boolean keep = isSelectAll
                            ? !excludeConfigs.contains(cid + ":" + mail)
                            : selectedConfigs.contains(cid + ":" + mail);
                    if (keep) {
                        list.add(new EdmUmailCustomerGroupMember(IdWorker.getId(), null, customer.getCustomerId(),
                                EdmUmailCustomerSourceEnum.CUSTOMER.getKey(), mail, contact.getContactName(), contact.getSex(),
                                contact.getDuty(), customer.getCountryName(), customer.getCustomerName(), customer.getCustomerStatus(),
                                2, new Date(), user.getTenantId()));
                    }
                }
            }
        }
        return list;
    }

    private List<CrmCustomerBaseEsVo> getCrmCustomerBaseEsVos(SecurityUserInfo user, NativeSearchQuery build, int pageCount, int pageSize) {
        build.setPageable(PageRequest.of(pageCount - 1, pageSize));
        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(build, CrmCustomerBaseEsVo.class, user.getOrgId());
        List<CrmCustomerBaseEsVo> records = searchHits.getSearchHits().stream().map(s -> s.getContent()).collect(Collectors.toList());
        return records;
    }

    private List<EdmUmailCustomerGroupMember> fetchCluesForStaticGroup(EdmUmailCampaignRecipientSaveVo req, SecurityUserInfo user, boolean isUpdate) {
        List<EdmUmailCustomerGroupMember> customerGroupMembers = new ArrayList<>();
        if (req.getClueMembers() == null) {
            return customerGroupMembers;
        }

        EdmUmailCustomerGroupMemberSaveReq creq = req.getClueMembers();
        if (isUpdate && Boolean.FALSE.equals(creq.getReFilter())) {
            if (req instanceof EdmUmailCustomerGroupSaveReq) {
                Long groupId = ((EdmUmailCustomerGroupSaveReq) req).getId();
                return customerGroupMemberMapper.selectList(new LambdaQueryWrapper<EdmUmailCustomerGroupMember>()
                        .eq(EdmUmailCustomerGroupMember::getGroupId, groupId)
                        .eq(EdmUmailCustomerGroupMember::getSource, EdmUmailCustomerSourceEnum.CLUE.getKey()));
            } else {
                return customerGroupMembers;
            }
        }

        if (Boolean.TRUE.equals(creq.getSelectAll())) {
            EdmUmailCluePageReq searchReq = new EdmUmailCluePageReq();
            if (CollUtil.isNotEmpty(creq.getExcludeDatas())) {
                List<Long> dataIds = creq.getExcludeDatas().stream().map(EdmUmailCustomerGroupMember::getDataId).collect(Collectors.toList());
                searchReq.setExcludeClueIds(dataIds);
            }
            searchReq.setOrgId(user.getOrgId());
            searchReq.setClueProfile(req.getClueProfile());
            List<EdmUmailCustomerGroupMember> clist = baseMapper.getCluesPage(searchReq);
            if (CollUtil.isNotEmpty(clist)) {
                for (EdmUmailCustomerGroupMember item : clist) {
                    if (StrUtil.isNotBlank(item.getMail()) && Validator.isEmail(item.getMail())) {
                        item.setId(IdWorker.getId());
                        item.setSource(EdmUmailCustomerSourceEnum.CLUE.getKey());
                        item.setCreateTime(new Date());
                        item.setTenantId(user.getTenantId());
                        customerGroupMembers.add(item);
                    }
                }
            }
        } else if (CollUtil.isNotEmpty(creq.getDatas())) {
            EdmUmailCluePageReq searchReq = new EdmUmailCluePageReq();
            List<Long> clueIds = creq.getDatas().stream().map(EdmUmailCustomerGroupMember::getDataId).distinct().collect(Collectors.toList());
            searchReq.setSelectedClueIds(clueIds);
            searchReq.setOrgId(user.getOrgId());
            List<EdmUmailCustomerGroupMember> clist = baseMapper.getCluesPage(searchReq);
            if (CollUtil.isNotEmpty(clist)) {
                for (EdmUmailCustomerGroupMember item : clist) {
                    if (StrUtil.isNotBlank(item.getMail()) && Validator.isEmail(item.getMail())) {
                        item.setId(IdWorker.getId());
                        item.setSource(EdmUmailCustomerSourceEnum.CLUE.getKey());
                        item.setCreateTime(new Date());
                        item.setTenantId(user.getTenantId());
                        customerGroupMembers.add(item);
                    }
                }
            }
        }
        return customerGroupMembers;
    }

    private List<EdmUmailCustomerGroupMember> fetchManualForStaticGroup(EdmUmailCampaignRecipientSaveVo req, SecurityUserInfo user) {
        List<EdmUmailCustomerGroupMember> list = new ArrayList<>();
        if (CollUtil.isNotEmpty(req.getManualMembers())) {
            for (EdmUmailCustomerGroupRelationSaveReq r : req.getManualMembers()) {
                if (StrUtil.isNotBlank(r.getMail()) && Validator.isEmail(r.getMail())) {
                    list.add(new EdmUmailCustomerGroupMember(IdWorker.getId(), null, null,
                            EdmUmailCustomerSourceEnum.MANUAL.getKey(), r.getMail(), r.getName(), r.getSex(),
                            r.getDuty(), r.getCountry(), null, null, null, new Date(), user.getTenantId()));
                }
            }
        }
        return list;
    }

    private List<EdmUmailCustomerGroupMember> fetchImportForStaticGroup(EdmUmailCampaignRecipientSaveVo req, SecurityUserInfo user) {
        List<EdmUmailCustomerGroupMember> list = new ArrayList<>();
        if (CollUtil.isNotEmpty(req.getImportMembers())) {
            for (EdmUmailCustomerGroupRelationSaveReq r : req.getImportMembers()) {
                list.add(new EdmUmailCustomerGroupMember(IdWorker.getId(), null, null,
                        EdmUmailCustomerSourceEnum.IMPORT.getKey(), r.getMail(), r.getName(), r.getSex(),
                        r.getDuty(), r.getCountry(), null, null, null, new Date(), user.getTenantId()));
            }
        }
        return list;
    }

    public Page<EdmUmailCustomerGroupDownListVo> getCampaignGroupPage(EdmUmailCustomerGroupPageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        Page<EdmUmailCustomerGroupDownListVo> edmUmailCustomerGroupPage = new Page<>(req.getPageNum(), req.getPageSize());
        // 查询列表
        return baseMapper.getCampaignGroupPage(edmUmailCustomerGroupPage, req);
    }

    public List<EdmUmailCustomerGroupMember> getStaticMemberListByGroupIds(List<Long> groupIds) {
        return customerGroupMemberMapper.selectList(new LambdaQueryWrapper<EdmUmailCustomerGroupMember>()
                .in(EdmUmailCustomerGroupMember::getGroupId, groupIds));
    }

    public List<EdmUmailCustomerGroup> getGroupListByGroupIds(List<Long> groupIds) {
        // 查询列表
        return baseMapper.selectByIds(groupIds);
    }

    public List<EdmUmailCustomerGroupMember> getDynamicGroupMemberListByGroupIds(List<EdmUmailCustomerGroup> dynamicGroups, SecurityUserInfo user) {
        if (CollUtil.isEmpty(dynamicGroups)) {
            return Collections.emptyList();
        }

        List<CompletableFuture<List<EdmUmailCustomerGroupMember>>> futures = dynamicGroups.stream()
                .map(dynamicGroup -> CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        EdmUmailCampaignRecipientSaveVo req = new EdmUmailCampaignRecipientSaveVo();
                        parseFilterJsonToReq(JSONObject.parseObject(dynamicGroup.getFilter()), req);
                        List<EdmUmailCustomerGroupMember> memberList = fetchCustomersForDynamicGroup(dynamicGroup.getId(), req, user);

                        if (CollUtil.isNotEmpty(memberList)) {
                            Map<String, EdmUmailCustomerGroupMember> deduplicateMap = repeatEdmUmailCustomerGroupMemberMap(memberList);
                            return new ArrayList<>(deduplicateMap.values());
                        }
                        return Collections.<EdmUmailCustomerGroupMember>emptyList();
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                }, threadPoolTaskExecutor))
                .collect(Collectors.toList());

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        List<EdmUmailCustomerGroupMember> members = new ArrayList<>();
        for (CompletableFuture<List<EdmUmailCustomerGroupMember>> future : futures) {
            try {
                members.addAll(future.get());
            } catch (Exception e) {
                log.error("获取动态客群数据失败", e);
                // 解包 CompletionException
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                if (cause instanceof ServiceException) {
                    throw (ServiceException) cause;
                }
                throw new ServiceException(EdmUmailErrorCode.GROUP_SELECT_ERROR);
            }
        }

        if (CollUtil.isNotEmpty(members)) {
            // 全局合并去重
            Map<String, EdmUmailCustomerGroupMember> deduplicateAllGroupMemberMap = repeatEdmUmailCustomerGroupMemberMap(members);
            members = new ArrayList<>(deduplicateAllGroupMemberMap.values());
        }
        return members;
    }

    private void validateDynamicGroupLimit(EdmUmailCustomerGroupSaveReq req, SecurityUserInfo user) {
        if (EdmUmailCustomerGroupTypeEnum.DYNAMIC.getKey().equals(req.getType())) {
            long totalHits = 0;
            BoolQueryBuilder boolQuery = buildAdvanceEsBoolQuery(req.getCustomerProfile(), req.getContactProfile(), user);
            NativeSearchQuery build = new NativeSearchQueryBuilder()
                    .withQuery(boolQuery)
                    .withTrackTotalHits(Boolean.TRUE)
                    .withPageable(org.springframework.data.domain.PageRequest.of(0, 1))
                    .build();
            SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(build, CrmCustomerBaseEsVo.class, user.getOrgId());
            totalHits += searchHits.getTotalHits();

            if (req.getClueMembers() != null) {
                if (Boolean.TRUE.equals(req.getClueMembers().getSelectAll())) {
                    EdmUmailCluePageReq searchReq = new EdmUmailCluePageReq();
                    if (CollUtil.isNotEmpty(req.getClueMembers().getExcludeDatas())) {
                        List<Long> dataIds = req.getClueMembers().getExcludeDatas().stream().map(EdmUmailCustomerGroupMember::getDataId).collect(Collectors.toList());
                        searchReq.setExcludeClueIds(dataIds);
                    }
                    searchReq.setOrgId(user.getOrgId());
                    searchReq.setClueProfile(req.getClueProfile());
                    Long clueCount = baseMapper.getCluesCount(searchReq);
                    if (clueCount != null) {
                        totalHits += clueCount;
                    }
                } else if (CollUtil.isNotEmpty(req.getClueMembers().getDatas())) {
                    totalHits += req.getClueMembers().getDatas().size();
                }
            }

            if (totalHits > 50000) {
                throw new ServiceException(EdmUmailErrorCode.GROUP_DYNAMIC_HITS_EXCEED_LIMIT);
            }
        }
    }

    private void validateStaticGroupLimit(EdmUmailCustomerGroupSaveReq req, SecurityUserInfo user) {
        if (EdmUmailCustomerGroupTypeEnum.STATIC.getKey().equals(req.getType())) {
            validateCampaignRecipientLimit(req, user, NumberConstants.FIFTY_THOUSAND);
        }
    }

    public void validateCampaignRecipientLimit(EdmUmailCampaignRecipientSaveVo req, SecurityUserInfo user, int limitCount) {
        long totalCount = 0;

        if (req.getCustomerMembers() != null) {
            if (Boolean.TRUE.equals(req.getCustomerMembers().getSelectAll())) {
                BoolQueryBuilder boolQuery = buildAdvanceEsBoolQuery(req.getCustomerProfile(), req.getContactProfile(), user);
                NativeSearchQuery build = new NativeSearchQueryBuilder()
                        .withQuery(boolQuery)
                        .withTrackTotalHits(Boolean.TRUE)
                        .withPageable(org.springframework.data.domain.PageRequest.of(0, 1))
                        .build();
                SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(build, CrmCustomerBaseEsVo.class, user.getOrgId());
                long esTotal = searchHits.getTotalHits();
                if (CollUtil.isNotEmpty(req.getCustomerMembers().getExcludeDatas())) {
                    esTotal -= req.getCustomerMembers().getExcludeDatas().size();
                }
                totalCount += Math.max(0, esTotal);
            } else if (CollUtil.isNotEmpty(req.getCustomerMembers().getDatas())) {
                totalCount += req.getCustomerMembers().getDatas().size();
            }
        }

        if (req.getClueMembers() != null) {
            if (Boolean.TRUE.equals(req.getClueMembers().getSelectAll())) {
                EdmUmailCluePageReq searchReq = new EdmUmailCluePageReq();
                if (CollUtil.isNotEmpty(req.getClueMembers().getExcludeDatas())) {
                    List<Long> dataIds = req.getClueMembers().getExcludeDatas().stream().map(EdmUmailCustomerGroupMember::getDataId).collect(Collectors.toList());
                    searchReq.setExcludeClueIds(dataIds);
                }
                searchReq.setOrgId(user.getOrgId());
                searchReq.setClueProfile(req.getClueProfile());
                Long clueCount = baseMapper.getCluesCount(searchReq);
                if (clueCount != null) {
                    totalCount += clueCount;
                }
            } else if (CollUtil.isNotEmpty(req.getClueMembers().getDatas())) {
                totalCount += req.getClueMembers().getDatas().size();
            }
        }

        if (CollUtil.isNotEmpty(req.getManualMembers())) {
            totalCount += req.getManualMembers().size();
        }

        if (CollUtil.isNotEmpty(req.getImportMembers())) {
            totalCount += req.getImportMembers().size();
        }

        if (totalCount > limitCount) {
            throw new ServiceException(EdmUmailErrorCode.GROUP_MEMBER_LIMIT_EXCEEDED);
        }
    }

    public List<EdmUmailCustomerGroupMember> getGroupMemberListByGroupId(EdmUmailCampaignRecipientSaveVo req, SecurityUserInfo user, boolean isUpdate) {
        CompletableFuture<List<EdmUmailCustomerGroupMember>> customerFuture = CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                return fetchCustomersForStaticGroup(req, user, isUpdate);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);

        CompletableFuture<List<EdmUmailCustomerGroupMember>> clueFuture = CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                return fetchCluesForStaticGroup(req, user, isUpdate);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);

        CompletableFuture<List<EdmUmailCustomerGroupMember>> manualFuture = CompletableFuture.supplyAsync(() ->
                fetchManualForStaticGroup(req, user), threadPoolTaskExecutor);

        CompletableFuture<List<EdmUmailCustomerGroupMember>> importFuture = CompletableFuture.supplyAsync(() ->
                fetchImportForStaticGroup(req, user), threadPoolTaskExecutor);

        CompletableFuture.allOf(customerFuture, clueFuture, manualFuture, importFuture).join();

        try {
            List<EdmUmailCustomerGroupMember> combined = new ArrayList<>();
            if (customerFuture.get() != null) {
                combined.addAll(customerFuture.get());
            }
            if (clueFuture.get() != null) {
                combined.addAll(clueFuture.get());
            }
            if (manualFuture.get() != null) {
                combined.addAll(manualFuture.get());
            }
            if (importFuture.get() != null) {
                combined.addAll(importFuture.get());
            }
            return combined;
        } catch (Exception e) {
            log.error("客群多线程查询异常", e);
            throw new ServiceException(EdmUmailErrorCode.GROUP_SELECT_ERROR);
        }
    }

    private void parseFilterJsonToReq(JSONObject filterJson, EdmUmailCampaignRecipientSaveVo req) {
        req.setCustomerProfile(parseConditionList(filterJson, "customerProfile"));
        req.setContactProfile(parseConditionList(filterJson, "contactProfile"));
        req.setFollowUpProfile(parseConditionList(filterJson, "followUpProfile"));
        req.setInterestProfile(parseConditionList(filterJson, "interestProfile"));
        req.setDealProfile(parseConditionList(filterJson, "dealProfile"));
    }

    private List<EdmUmailAdvancedConditionVo> parseConditionList(JSONObject filterJson, String key) {
        if (!filterJson.containsKey(key)) {
            return null;
        }
        JSONArray arr = filterJson.getJSONArray(key);
        if (arr == null || arr.isEmpty()) {
            return null;
        }
        return arr.toJavaList(EdmUmailAdvancedConditionVo.class);
    }

    public List<EdmUmailCustomerGroupMember> fetchCustomersForDynamicGroup(Long groupId, EdmUmailCampaignRecipientSaveVo req, SecurityUserInfo user) {
        Long targetMailType = null;
        if (CollUtil.isNotEmpty(req.getContactProfile())) {
            for (EdmUmailAdvancedConditionVo cond : req.getContactProfile()) {
                if ("mailType".equals(cond.getKey()) && CollUtil.isNotEmpty(cond.getValue())) {
                    targetMailType = Long.parseLong(cond.getValue().get(0).getId().toString());
                }
            }
        }
        boolean takeCommon = (targetMailType == null || targetMailType == 1L);
        boolean takeAlt = (targetMailType == null || targetMailType == 2L);

        BoolQueryBuilder boolQuery = buildAdvanceEsBoolQuery(req.getCustomerProfile(), req.getContactProfile(), user);
        int pageSize = 5000;
        int pageCount = 1;
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.EDM_CUSTOMER_INCLUDE_FIELDS).build();
        NativeSearchQueryBuilder builder = new NativeSearchQueryBuilder();
        NativeSearchQuery build = builder.withQuery(boolQuery).withSourceFilter(sourceFilter).withTrackTotalHits(Boolean.TRUE).build();
        List<EdmUmailCustomerGroupMember> result = new ArrayList<>();
        while (true) {
            build.setPageable(PageRequest.of(pageCount - NumberConstants.ONE, pageSize));
            SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(build, CrmCustomerBaseEsVo.class, user.getOrgId());
            List<CrmCustomerBaseEsVo> records = searchHits.getSearchHits().stream().map(s -> s.getContent()).collect(Collectors.toList());

            if (CollUtil.isEmpty(records)) {
                break;
            }

            List<EdmUmailCustomerGroupMember> coordLines = new ArrayList<>();
            for (CrmCustomerBaseEsVo c : records) {
                if (CollUtil.isEmpty(c.getContacts())) {
                    continue;
                }
                for (CrmContactEsVo contact : c.getContacts()) {
                    if (contact.getContactStatus() != null && contact.getContactStatus() == 0) {
                        if (takeCommon && StrUtil.isNotBlank(contact.getCommonMail()) && Validator.isEmail(contact.getCommonMail())) {
                            coordLines.add(new EdmUmailCustomerGroupMember(IdWorker.getId(), null, c.getCustomerId(),
                                    EdmUmailCustomerSourceEnum.CUSTOMER.getKey(), contact.getCommonMail(), contact.getContactName(), contact.getSex(), contact.getDuty(),
                                    c.getCountryName(), c.getCustomerName(), c.getCustomerStatus(), 1, new Date(), user.getTenantId()));
                        }
                        if (takeAlt && StrUtil.isNotBlank(contact.getAlternativeMail()) && Validator.isEmail(contact.getAlternativeMail())) {
                            coordLines.add(new EdmUmailCustomerGroupMember(IdWorker.getId(), null, c.getCustomerId(),
                                    EdmUmailCustomerSourceEnum.CUSTOMER.getKey(), contact.getAlternativeMail(), contact.getContactName(), contact.getSex(), contact.getDuty(),
                                    c.getCountryName(), c.getCustomerName(), c.getCustomerStatus(), 2, new Date(), user.getTenantId()));
                        }
                    }
                }
            }
            if (CollUtil.isNotEmpty(coordLines)) {
                coordLines.forEach(line -> line.setGroupId(groupId));
                result.addAll(coordLines);
            }
            if (records.size() < pageSize) {
                break;
            }
            pageCount++;
        }
        return result;
    }

    public void deleteCustomerGroupMemberForUpdate(EdmUmailCustomerGroupSaveReq req) {
        EdmUmailCustomerGroupMemberSaveReq customerMembers = req.getCustomerMembers();
        if (Objects.nonNull(customerMembers)) {
            if (Boolean.TRUE.equals(customerMembers.getReFilter())) {
                customerGroupMemberMapper.delete(new LambdaQueryWrapper<EdmUmailCustomerGroupMember>()
                        .eq(EdmUmailCustomerGroupMember::getGroupId, req.getId())
                        .eq(EdmUmailCustomerGroupMember::getSource, EdmUmailCustomerSourceEnum.CUSTOMER.getKey()));
            }
        }
        EdmUmailCustomerGroupMemberSaveReq clueMembers = req.getClueMembers();
        if (Objects.nonNull(clueMembers)) {
            if (Boolean.TRUE.equals(clueMembers.getReFilter())) {
                customerGroupMemberMapper.delete(new LambdaQueryWrapper<EdmUmailCustomerGroupMember>()
                        .eq(EdmUmailCustomerGroupMember::getGroupId, req.getId())
                        .eq(EdmUmailCustomerGroupMember::getSource, EdmUmailCustomerSourceEnum.CLUE.getKey()));
            }
        }
        customerGroupMemberMapper.delete(new LambdaQueryWrapper<EdmUmailCustomerGroupMember>()
                .eq(EdmUmailCustomerGroupMember::getGroupId, req.getId())
                .in(EdmUmailCustomerGroupMember::getSource, EdmUmailCustomerSourceEnum.MANUAL.getKey(), EdmUmailCustomerSourceEnum.IMPORT.getKey()));
    }
}
