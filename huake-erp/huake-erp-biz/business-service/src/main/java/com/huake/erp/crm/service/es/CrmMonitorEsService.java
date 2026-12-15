package com.huake.erp.crm.service.es;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.enums.CustomerDateTypeEnum;
import com.huake.erp.crm.enums.CustomerFilterRangeTypeEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmCommonParamService;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmOpenPoolService;
import com.huake.erp.crm.util.DateEsConvertUtils;
import com.huake.erp.crm.util.ElasticSearchDateUtil;
import com.huake.erp.crm.util.ElasticSearchFunnelUtil;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchSortUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserEsVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerDeptEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.NestedQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.script.Script;
import org.elasticsearch.search.sort.SortBuilder;
import org.elasticsearch.search.sort.SortBuilders;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilterBuilder;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.data.elasticsearch.core.query.ScriptField;
import org.springframework.data.elasticsearch.core.query.SourceFilter;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 监管客户es服务类
 *
 * @author heyangyang
 * @since 2024-05-27
 */
@Service
public class CrmMonitorEsService {

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private ElasticSearchUtils elasticSearchUtils;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private EsDataScopeService esDataScopeService;
    @Resource
    private CrmOpenPoolService openPoolService;

    /**
     * 分页数据处理
     *
     * @param reqVo 请求参数
     * @return BaseResult<Page < CrmCustomerListVo>>
     */
    public BaseResult<Page<CrmCustomerListVo>> page(CrmCustomerBaseDynamicDataPageSelVo reqVo) {
        // 分页
        PageRequest pageRequest = PageRequest.of(reqVo.getPageNum() - NumberConstants.ONE, reqVo.getPageSize());

        // 排序
        List<SortBuilder<?>> sort = buildEsPageSort(reqVo);

        // 设置源字段过滤
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.MONITOR_INCLUDE_FIELDS).build();

        // 查询条件设置
        NativeSearchQueryBuilder boolQueryBuilder = setBoolQueryParam(reqVo);

        // 添加分管人查询条件
        addChargeUserParam(boolQueryBuilder, reqVo);

        NativeSearchQuery query = boolQueryBuilder
                .withSourceFilter(sourceFilter)
                .withPageable(pageRequest)
                .withSorts(sort)
                .withTrackTotalHits(Boolean.TRUE)
                .build();
        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, reqVo.getOrgId());

        // 全部数据返回
        List<CrmCustomerListVo> list = searchHits.getSearchHits().stream().map(s -> {
            CrmCustomerListVo crmCustomerListVo = new CrmCustomerListVo();
            CrmCustomerBaseEsVo content = s.getContent();
            BeanUtils.copyProperties(content, crmCustomerListVo);
            crmCustomerListVo.setReleaseDate(content.getMaxReleaseDate());

            // 设置分管人
            List<CrmChargeUserEsVo> chargeUsers = content.getChargeUsers();
            if (CollUtil.isNotEmpty(chargeUsers)) {
                List<CrmChargeUserVo> crmChargeUserVos = Lists.newArrayList();
                for (CrmChargeUserEsVo chargeUser : chargeUsers) {
                    // 最后分管人不进行数据展示
                    if (BooleanUtils.isTrue(chargeUser.getIsLastPersonCharge())) {
                        continue;
                    }
                    CrmChargeUserVo userVo = BeanUtil.copyProperties(chargeUser, CrmChargeUserVo.class, "followedUpReasonI18n");
                    userVo.setRealName(chargeUser.getUserName());
                    // ES 中 followedUpReasonI18n 是 String 类型 (JSON 字符串),需要转换为 I18nParam
                    crmChargeUserVos.add(userVo);
                }
                crmCustomerListVo.setChargeUsers(crmChargeUserVos);
            }
            // 设置部门id
            List<CrmCustomerDeptEsVo> depts = content.getDepts();
            if (CollUtil.isNotEmpty(depts)) {
                crmCustomerListVo.setDeptIds(depts.stream().filter(Objects::nonNull).map(CrmCustomerDeptEsVo::getDeptId).toList());
            }

            Map extraField = content.getExtraField();
            if (CollUtil.isNotEmpty(extraField) && Objects.equals(content.getCustomerStatus(), CustomerStatusEnum.NORMAL.getValue())) {
                crmCustomerListVo.setFollowedUpReason((String) extraField.getOrDefault("followedUpReason", ""));
                crmCustomerListVo.setReleaseDate(DateEsConvertUtils.toDate(extraField.get("releaseTimeStamp")));
            }
            return crmCustomerListVo;
        }).toList();
        Page<CrmCustomerListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize(), searchHits.getTotalHits());
        page.setRecords(list);

        // 私海
        crmCustomerBaseService.handlerPageResult(list);
//        setCrmChargeUser(list);
        setDeptName(list);
        CrmCommonParamService.handlerReleaseData(reqVo.getReleaseHighSea(), list);
        // 设置收藏信息
        crmCustomerBaseService.setFavourite(list);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 设置客户所属团队
     *
     * @param records     返回数据
     * @param userDeptMap 用户所属团队信息
     */
    private static void dealPrivateData(List<CrmCustomerListVo> records, Map<Long, List<SysDept>> userDeptMap) {
        for (CrmCustomerListVo r : records) {
            r.setDeptList(Lists.newArrayList());
            // 非私海以及公海客户 无部门信息
            if (!Objects.equals(CustomerStatusEnum.NORMAL.getValue(), r.getCustomerStatus())) {
                continue;
            }

            List<SysDept> allDeptList = Lists.newArrayList();
            for (CrmChargeUserVo chargeUser : r.getChargeUsers()) {
                // 过滤已存在的部门
                List<Long> allDeptIdList = allDeptList.stream().map(SysDept::getDeptId).toList();
                List<SysDept> depts = userDeptMap.getOrDefault(chargeUser.getUserId(), Lists.newArrayList());
                List<SysDept> addDeptList = depts.stream().filter(dept -> !allDeptIdList.contains(dept.getDeptId())).toList();
                if (CollUtil.isNotEmpty(addDeptList)) {
                    allDeptList.addAll(addDeptList);
                }
            }
            r.setDeptList(allDeptList);
        }
    }

    /**
     * 设置公海查询范围搜索
     *
     * @return 是否返回数据 不为空直接返回 空 往下查询
     */
    public void setOpenRange(CrmCustomerBaseDynamicDataPageSelVo selVo) {

        //根据权限过滤可见部门列表（包含子部门）
        List<Long> deptList = openPoolService.getAllDeptIds();
        if (CollUtil.isNotEmpty(deptList)) {
            if (CollUtil.isNotEmpty(selVo.getDeptIds())) {
                List<Long> selectDeptIds = selVo.getDeptIds();
                //此处理论上取两个集合的交集，但是以为预选的部门只可能为权限下的部门，因此此处制作过滤处理即可
                selVo.setOpenPoolAuthDeptIds(selectDeptIds.stream().filter(deptList::contains).toList());
            } else {
                selVo.setOpenPoolAuthDeptIds(deptList);
            }
        } else {
            selVo.setOpenPoolAuthDeptIds(selVo.getDeptIds());
        }
    }

    /**
     * 设置查询条件
     *
     * @param pageQueryParam 请求参数
     * @return 拼接后的参数
     */
    public NativeSearchQueryBuilder setBoolQueryParam(CrmCustomerBaseDynamicDataPageSelVo pageQueryParam) {
        NativeSearchQueryBuilder nativeSearchQueryBuilder = new NativeSearchQueryBuilder();
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();

        // 成交状态检索
        if (CollUtil.isNotEmpty(pageQueryParam.getDealStatusList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("dealStatus", pageQueryParam.getDealStatusList()));
        }

        // 跟进状态
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getTraceStatusList(), CrmCustomerBaseEsVo::getTraceStatusName);

        // 客户等级
        if (CollUtil.isNotEmpty(pageQueryParam.getCustomerLevelList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("customerLevel", pageQueryParam.getCustomerLevelList()));
        }

        // 客户来源
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getCustomerSourceList(), CrmCustomerBaseEsVo::getCustomerSourceName);

        // 业务类型
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getBusinessTypeList(), CrmCustomerBaseEsVo::getBusinessTypeName);

        // 客户类型
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getCustomerTypeList(), CrmCustomerBaseEsVo::getCustomerTypeName);

        // 星界标签
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getStarLevelList(), CrmCustomerBaseEsVo::getStarLevelName);

        // 红旗客户
        if (Objects.nonNull(pageQueryParam.getHasRed())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("hasRed", pageQueryParam.getHasRed()));
        }
        // 客户标签
        if (CollUtil.isNotEmpty(pageQueryParam.getCustomerTagList())) {
            boolQueryBuilder.filter(QueryBuilders.nestedQuery("customerTags",
                    QueryBuilders.termsQuery("customerTags.customerTagName", pageQueryParam.getCustomerTagList()),
                    ScoreMode.None));
        }
        timeSearchCondition(boolQueryBuilder, pageQueryParam);
        // 高级搜索联系时间双段筛选（rangeType换算幂等兜底，ES列表与漏斗共用本入口）
        CustomerFilterRangeTypeEnum.resolvePeriod(pageQueryParam.getContactTimeFilter());
        ElasticSearchParamUtil.contactPeriodFilter(boolQueryBuilder, pageQueryParam.getContactTimeFilter());
        // 组织 + 租户id
        ElasticSearchParamUtil.queryBaseOrg(boolQueryBuilder, pageQueryParam.getOrgId(), pageQueryParam.getTenantId());
        // 常规搜索
        ElasticSearchParamUtil.buildGeneralQuery(pageQueryParam.getKeyword(), boolQueryBuilder, pageQueryParam.getLang());
        boolQueryBuilder.filter(QueryBuilders.termQuery("hasSupervise", Boolean.TRUE));
        // 高级查询条件
        ElasticSearchParamUtil.buildAdvancedQuery(pageQueryParam.getAdvancedList(), boolQueryBuilder, pageQueryParam.getLang());
        // 不在回收站
        boolQueryBuilder.filter(QueryBuilders.termQuery("recycleType", NormalDeleteEnum.NORMAL.getKey()));
        return nativeSearchQueryBuilder.withQuery(boolQueryBuilder);
    }

    /**
     * 构建私海+or+公海+or+静默客户的各自的查询条件
     *
     * @param boolQueryBuilder         查询条件
     * @param nativeSearchQueryBuilder
     */
    public void chargeUserParam(BoolQueryBuilder boolQueryBuilder, CrmCustomerBaseDynamicDataPageSelVo reqVo, NativeSearchQueryBuilder nativeSearchQueryBuilder) {
        // 私海客户
        BoolQueryBuilder privateBoolQueryBuilder = buildPrivateQuery(reqVo);
        // 公海客户
        BoolQueryBuilder openBoolQueryBuilder = buildOpenQuery(reqVo);
        BoolQueryBuilder should = QueryBuilders.boolQuery();
        if (privateBoolQueryBuilder.hasClauses()) {
            should.should(privateBoolQueryBuilder);
//            buildCustomerType(reqVo, nativeSearchQueryBuilder);
        }
        if (openBoolQueryBuilder.hasClauses()) {
            should.should(openBoolQueryBuilder);
        }
        if ((CollUtil.isNotEmpty(reqVo.getChargeUserIds()) && reqVo.getChargeUserIds().contains(NullDefaultConstants.NULL_LONG))
            || (CollUtil.isNotEmpty(reqVo.getDeptIds()) && reqVo.getDeptIds().contains(NullDefaultConstants.NULL_LONG))
            || (CollUtil.isEmpty(reqVo.getChargeUserIds()) && CollUtil.isEmpty(reqVo.getDeptIds()))) {
            BoolQueryBuilder otherBoolQueryBuilder = QueryBuilders.boolQuery();
            otherBoolQueryBuilder.filter(QueryBuilders.termsQuery("customerStatus", CollUtil.toList(CustomerStatusEnum.CUSTOMER_POOL.getValue())));
            should.should(otherBoolQueryBuilder);
        }
        if (should.hasClauses()) {
            should.minimumShouldMatch(NumberConstants.ONE);
            boolQueryBuilder.filter(should);
        }
    }

    public BoolQueryBuilder buildOpenQuery(CrmCustomerBaseDynamicDataPageSelVo reqVo) {
        BoolQueryBuilder openBoolQueryBuilder = QueryBuilders.boolQuery();
        // 存在分管人查询且不包含空的情况下,不查公海客户
        if (CollUtil.isNotEmpty(reqVo.getChargeUserIds()) && !reqVo.getChargeUserIds().contains(NullDefaultConstants.NULL_LONG)) {
            return openBoolQueryBuilder;
        }
        openBoolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ONE));
        // 部门过滤
        ElasticSearchFunnelUtil.collNullNestedLongHandler(openBoolQueryBuilder,
                reqVo.getDeptIds(), CrmEsConstant.CUSTOMER_DEPT, CrmEsConstant.CUSTOMER_DEPT_FIELD_NAME);
        return openBoolQueryBuilder;
    }

    /**
     * 私海客户
     *
     * @return {@link BoolQueryBuilder }
     */
    public BoolQueryBuilder buildPrivateQuery(CrmCustomerBaseDynamicDataPageSelVo reqVo) {
        List<Long> chargeUserIds = reqVo.getUserIds();
        if (CollUtil.isNotEmpty(reqVo.getChargeUserIds())) {
            chargeUserIds.addAll(reqVo.getChargeUserIds());
        }
        BoolQueryBuilder privateBoolQueryBuilder = QueryBuilders.boolQuery();
        privateBoolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ZERO));
        // 分管人嵌套查询
        BoolQueryBuilder chargeBboolQueryBuilder = QueryBuilders.boolQuery();
        if (CollUtil.isNotEmpty(chargeUserIds)) {
            chargeBboolQueryBuilder.filter(QueryBuilders.termsQuery("chargeUsers.userId", chargeUserIds));
        }
        esDataScopeService.handleDataScope(chargeBboolQueryBuilder, "", "chargeUsers.userId");
        // 如果没有查询条件则不拼接，如果有再拼接
        if (chargeBboolQueryBuilder.hasClauses()) {
            NestedQueryBuilder chargeUsersNestedQueryBuilder = QueryBuilders.nestedQuery("chargeUsers", chargeBboolQueryBuilder, ScoreMode.None);
            privateBoolQueryBuilder.filter(chargeUsersNestedQueryBuilder);
        }
        return privateBoolQueryBuilder;
    }

    /**
     * 设置客户列表所属团队 当前组织的第一个团队名称
     *
     * @param records 客户分页列表数据
     */
    private void setDeptName(List<CrmCustomerListVo> records) {
        Set<List<CrmChargeUserVo>> users = records.stream()
                .filter(o -> Objects.equals(CustomerStatusEnum.NORMAL.getValue(), o.getCustomerStatus()))
                .map(CrmCustomerListVo::getChargeUsers)
                .collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(users)) {
            // 获取团队所有用户信息
            Set<Long> userIds = new HashSet<>();
            for (List<CrmChargeUserVo> userList : users) {
                userIds.addAll(userList.stream().map(CrmChargeUserVo::getUserId).toList());
            }

            // 获取用户对应的团队信息
            List<SysUserDeptRespVo> userDeptResps =
                    sysDeptService.getUserDeptByUserIds(SecurityUtil.getUser().getOrgId(), userIds);
            Map<Long, List<SysDept>> userDeptMap =
                    userDeptResps.stream().collect(
                            Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts));
            dealPrivateData(records, userDeptMap);
        }

        Set<List<Long>> openSeaDeptIds = records.stream()
                .filter(o -> Objects.equals(CustomerStatusEnum.PUBLIC.getValue(), o.getCustomerStatus())
                             && CollUtil.isNotEmpty(o.getDeptIds()))
                .map(CrmCustomerListVo::getDeptIds)
                .collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(openSeaDeptIds)) {
            Set<Long> deptIds = openSeaDeptIds.stream().filter(CollUtil::isNotEmpty).flatMap(Collection::stream).collect(Collectors.toSet());
            List<SysDept> deptList = sysDeptService.listByIds(deptIds);
            dealOpenSeaData(records, deptList);
        }
    }

    private void dealOpenSeaData(List<CrmCustomerListVo> records, List<SysDept> deptList) {
        for (CrmCustomerListVo r : records) {
            if (!Objects.equals(CustomerStatusEnum.PUBLIC.getValue(), r.getCustomerStatus())
                || CollUtil.isEmpty(r.getDeptIds())) {
                continue;
            }
            r.setDeptList(deptList.stream().filter(dept -> r.getDeptIds().contains(dept.getDeptId())).toList());
        }
    }

    /**
     * 公、私海分管人信息添加
     *
     * @param nativeSearchQueryBuilder 查询条件
     * @param reqVo                    请求参数
     */
    private void addChargeUserParam(NativeSearchQueryBuilder nativeSearchQueryBuilder, CrmCustomerBaseDynamicDataPageSelVo reqVo) {
        // 1. 获取已有的查询条件
        NativeSearchQuery existingQuery = nativeSearchQueryBuilder.build();
        QueryBuilder existingBoolQuery = existingQuery.getQuery();

        // 2. 构建分管人查询条件
        BoolQueryBuilder chargeUserQueryBuilder = QueryBuilders.boolQuery();
        chargeUserParam(chargeUserQueryBuilder, reqVo, nativeSearchQueryBuilder);

        // 3. 创建一个新的 BoolQuery，将已有的查询条件和分管人条件组合起来
        BoolQueryBuilder newBoolQuery = QueryBuilders.boolQuery();
        if (existingBoolQuery != null) {
            newBoolQuery.must(existingBoolQuery); // 保留原有的所有查询条件
        }
        newBoolQuery.must(chargeUserQueryBuilder); // 添加分管人查询条件

        // 4. 将新的查询条件设置回构建器
        nativeSearchQueryBuilder.withQuery(newBoolQuery);
    }

    /**
     * 构建客户范围查询条件
     *
     * @param pageQueryParam           查询参数
     * @param nativeSearchQueryBuilder 查询条件
     */
    public void buildCustomerType(CrmCustomerBaseDynamicDataPageSelVo pageQueryParam, NativeSearchQueryBuilder nativeSearchQueryBuilder) {
        Script script = new Script(Script.DEFAULT_SCRIPT_TYPE, Script.DEFAULT_SCRIPT_LANG,
                """
                        Map results = new HashMap();
                        long minReleaseDate = 0L;
                        String followedUpReason = "";
                        for (user in params._source.chargeUsers) {
                          if(null != user.releaseTimeStamp) {
                            if (minReleaseDate == 0L) {
                              if (user.isFollowedUp == true) {
                                followedUpReason = user.followedUpReason;  
                              }
                              minReleaseDate = user.releaseTimeStamp;
                            }
                            if (user.releaseTimeStamp < minReleaseDate) {
                              if (user.isFollowedUp == true) {
                                followedUpReason = user.followedUpReason;  
                              }
                              minReleaseDate = user.releaseTimeStamp;
                            }
                          }
                        }
                        results.put("releaseTimeStamp", minReleaseDate);
                        results.put("followedUpReason", followedUpReason);
                        return results;
                        """, Map.of("currentUserId", pageQueryParam.getCurrentUserId()));
        ScriptField scriptField = new ScriptField("extraField", script);
        nativeSearchQueryBuilder.withScriptField(scriptField);
    }

    /**
     * 时间检索
     *
     * @param boolQueryBuilder 查询条件
     * @param pageQueryParam   请求参数
     */
    private void timeSearchCondition(BoolQueryBuilder boolQueryBuilder, CrmCustomerBaseDynamicDataPageSelVo pageQueryParam) {
        if (ObjectUtil.hasNull(pageQueryParam.getStartDate(), pageQueryParam.getEndDate(), pageQueryParam.getDateType())) {
            return;
        }

        if (CustomerDateTypeEnum.isCreate(pageQueryParam.getDateType())) {
            // 创建时间排序
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("createTime", pageQueryParam.getStartDate()));
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("createTime", pageQueryParam.getEndDate()));
        } else if (CustomerDateTypeEnum.isContact(pageQueryParam.getDateType())) {
            // 联系时间
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("contactTime", pageQueryParam.getStartDate()));
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("contactTime", pageQueryParam.getEndDate()));
        } else if (CustomerDateTypeEnum.isCharge(pageQueryParam.getDateType())) {
            // 分管时间
            ElasticSearchDateUtil.buildPrivateChargeTime(boolQueryBuilder, pageQueryParam);
        } else if (CustomerDateTypeEnum.isRelease(pageQueryParam.getDateType())) {
            // 释放时间
            ElasticSearchDateUtil.buildPrivateReleaseTime(boolQueryBuilder, pageQueryParam);
        }
    }

    /**
     * 构建排序
     *
     * @param reqVo 请求参数
     * @return List<SortBuilder < ?>>
     */
    private List<SortBuilder<?>> buildEsPageSort(CrmCustomerBaseDynamicDataPageSelVo reqVo) {
        List<SortBuilder<?>> sort = new ArrayList<>();
        if (StringUtils.isNotBlank(reqVo.getReleaseDataSort())) {
            sort.add(SortBuilders.fieldSort("maxReleaseDate").order("desc".equalsIgnoreCase(reqVo.getReleaseDataSort()) ? SortOrder.DESC : SortOrder.ASC));
            return sort;
        }
        // 构建团队/个人 分管时间排序
        if (StringUtils.isNotBlank(reqVo.getMinChargeDateSort())) {
            sort.add(SortBuilders.fieldSort("minChargeDate").order("desc".equalsIgnoreCase(reqVo.getMinChargeDateSort()) ? SortOrder.DESC : SortOrder.ASC));
        }
        // 根据范围不同搜索不同的数据
        sort.addAll(ElasticSearchSortUtil.sort(reqVo.getContactDataSort(), reqVo.getCreateDateSort(), null));
        return sort;
    }

}
