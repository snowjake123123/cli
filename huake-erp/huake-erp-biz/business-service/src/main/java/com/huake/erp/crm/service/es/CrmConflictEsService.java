package com.huake.erp.crm.service.es;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.enums.RecycleTypeEnum;
import com.huake.erp.crm.service.CrmCustomerFavouriteService;
import com.huake.erp.crm.service.CrmCustomerTagService;
import com.huake.erp.crm.util.ElasticSearchFunnelUtil;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchSortUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.CrmCustomerConflictReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserEsVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerConflictPageVo;
import com.huake.erp.crm.vo.resp.CrmCustomerDeptEsVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.enums.LangEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.util.DictUtils;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import io.netty.util.internal.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.NestedQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.sort.SortBuilder;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilterBuilder;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.data.elasticsearch.core.query.SourceFilter;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 冲突查询es服务类
 *
 * @author heyangyang
 * @since 2024-05-27
 */
@Service
@Slf4j
public class CrmConflictEsService {

    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private ElasticSearchUtils elasticSearchUtils;
    @Resource
    private CrmCustomerTagService crmCustomerTagService;
    @Resource
    private CrmCustomerFavouriteService crmCustomerFavouriteService;
    @Resource
    private EsDataScopeService esDataScopeService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 设置客户所属团队
     *
     * @param records     返回数据
     * @param userDeptMap 用户所属团队信息
     */
    private static void dealData(List<CrmCustomerConflictPageVo> records, Map<Long, List<SysDept>> userDeptMap) {
        for (CrmCustomerConflictPageVo r : records) {
            r.setTeamName(StringUtils.EMPTY);
            // 非私海以及公海客户 无部门信息
            if (!Arrays.asList(CustomerStatusEnum.NORMAL.getValue(), CustomerStatusEnum.PUBLIC.getValue())
                    .contains(r.getCustomerStatus())) {
                continue;
            }

            List<SysDept> allDeptList = Lists.newArrayList();
            if (CollUtil.isNotEmpty(r.getChargeUsers())) {
                for (CrmChargeUserVo chargeUser : r.getChargeUsers()) {
                    // 过滤已存在的部门
                    List<Long> allDeptIdList = allDeptList.stream().map(SysDept::getDeptId).toList();
                    List<SysDept> depts = userDeptMap.getOrDefault(chargeUser.getUserId(), Lists.newArrayList());
                    List<SysDept> addDeptList = depts.stream().filter(dept -> !allDeptIdList.contains(dept.getDeptId())).toList();
                    if (CollUtil.isNotEmpty(addDeptList)) {
                        allDeptList.addAll(addDeptList);
                    }
                }
            }
            r.setTeamName(allDeptList.stream().map(SysDept::getDeptName).collect(Collectors.joining(StrPool.COMMA)));
        }
    }

    /**
     * es 获取冲突查询数据调整
     *
     * @param reqVo 查询条件
     * @return 分页数据
     */
    public Page<CrmCustomerConflictPageVo> conflictPage(CrmCustomerConflictReqVo reqVo, SecurityUserInfo user, List<Integer> customerStatus) {
        // 分页
        PageRequest pageRequest = PageRequest.of(reqVo.getPageNum() - NumberConstants.ONE, reqVo.getPageSize());

        // 排序
        List<SortBuilder<?>> sort = getSortBuilder(reqVo);

        // 设置源字段过滤
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.CONFLICT_INCLUDE_FIELDS).build();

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

        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, user.getOrgId());

        // 全部数据返回
        List<CrmCustomerConflictPageVo> list = searchHits.getSearchHits().stream().map(s -> {
            CrmCustomerConflictPageVo crmCustomerListVo = new CrmCustomerConflictPageVo();
            BeanUtils.copyProperties(s.getContent(), crmCustomerListVo);
            // 设置分管人/原分管人
            List<CrmChargeUserEsVo> chargeUsers = s.getContent().getChargeUsers();
            if (CollUtil.isNotEmpty(chargeUsers)) {
                List<CrmChargeUserEsVo> chargeUserEsVos = Lists.newArrayList();
                if (customerStatus.contains(crmCustomerListVo.getCustomerStatus())) {
                    if (crmCustomerListVo.getCustomerStatus().equals(CustomerStatusEnum.NORMAL.getValue())) {
                        // 分管人
                        chargeUserEsVos.addAll(chargeUsers.stream().filter(c -> !c.getIsLastPersonCharge()).collect(Collectors.toList()));
                    } else if (crmCustomerListVo.getCustomerStatus().equals(CustomerStatusEnum.PUBLIC.getValue())) {
                        // 原分管人
                        List<CrmChargeUserEsVo> oldChargeUsers = chargeUsers.stream().filter(CrmChargeUserEsVo::getIsLastPersonCharge).collect(Collectors.toList());
                        chargeUserEsVos.add(oldChargeUsers.get(0));
                    }
                }
                if (CollUtil.isNotEmpty(chargeUserEsVos)) {
                    List<CrmChargeUserVo> chargeUserVos = chargeUserEsVos.stream().map(c -> {
                        CrmChargeUserVo userVo = BeanUtil.copyProperties(c, CrmChargeUserVo.class, "followedUpReasonI18n");
                        userVo.setRealName(c.getUserName());
                        return userVo;
                    }).collect(Collectors.toList());
                    crmCustomerListVo.setChargeUsers(chargeUserVos);
                }
                // 设置部门id
                List<CrmCustomerDeptEsVo> depts = s.getContent().getDepts();
                if (CollUtil.isNotEmpty(depts)) {
                    crmCustomerListVo.setDeptIds(depts.stream().filter(Objects::nonNull).map(CrmCustomerDeptEsVo::getDeptId).toList());
                }
            }
            return crmCustomerListVo;
        }).toList();
        Page<CrmCustomerConflictPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize(), searchHits.getTotalHits());
        page.setRecords(list);

        // 设置参数
        setPageData(list);

        // 设置当前操作人收藏信息
        setFavouriteStatus(list);
        return page;
    }

    private void addChargeUserParam(NativeSearchQueryBuilder nativeSearchQueryBuilder, CrmCustomerConflictReqVo reqVo) {
        // 1. 获取已有的查询条件
        NativeSearchQuery existingQuery = nativeSearchQueryBuilder.build();
        QueryBuilder existingBoolQuery = existingQuery.getQuery();

        // 2. 构建分管人查询条件
        BoolQueryBuilder chargeUserQueryBuilder = QueryBuilders.boolQuery();
        chargeUserParam(chargeUserQueryBuilder, reqVo);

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
     * es 获取冲突查询数据调整
     *
     * @param reqVo 查询条件
     * @return 分页数据
     */
    public BaseResult<Page<CrmCustomerConflictPageVo>> mergePage(CrmCustomerConflictReqVo reqVo) {
        // 分页
        PageRequest pageRequest = PageRequest.of(reqVo.getPageNum() - NumberConstants.ONE, reqVo.getPageSize());
        // 排序
        List<SortBuilder<?>> sort = ElasticSearchSortUtil.sort(reqVo.getContactDataSort(), reqVo.getCreateDateSort(), null);
        // 设置源字段过滤
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.MERGE_INCLUDE_FIELDS).build();
        // 查询条件设置
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();
        // 构建 私海 公海
        mergePageChargeUserParam(boolQueryBuilder, reqVo);
        // 组织 + 租户id
        ElasticSearchParamUtil.queryBaseOrg(boolQueryBuilder, reqVo.getOrgId(), reqVo.getTenantId());
        // 关键字常规查询
        ElasticSearchParamUtil.buildMailQuery(reqVo.getKeyword(), boolQueryBuilder);
        // 成交状态查询
        if (CollUtil.isNotEmpty(reqVo.getDealStatusList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("dealStatus", reqVo.getDealStatusList()));
        }
        // 是否查询回收站
        if (!reqVo.getContainRecycle()) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("recycleType", NormalDeleteEnum.NORMAL.getKey()));
        }
        NativeSearchQuery query = new NativeSearchQueryBuilder()
                .withQuery(boolQueryBuilder)
                .withSourceFilter(sourceFilter)
                .withPageable(pageRequest)
                .withSorts(sort)
                .withTrackTotalHits(Boolean.TRUE)
                .build();

        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, reqVo.getOrgId());
        // 全部数据返回
        List<CrmCustomerConflictPageVo> list = searchHits.getSearchHits().stream().map(s -> {
            CrmCustomerConflictPageVo crmCustomerListVo = new CrmCustomerConflictPageVo();
            BeanUtils.copyProperties(s.getContent(), crmCustomerListVo);
            // 设置分管人
            List<CrmChargeUserEsVo> chargeUsers = s.getContent().getChargeUsers();
            if (CollUtil.isNotEmpty(chargeUsers)) {
                List<CrmChargeUserVo> crmChargeUserVos = Lists.newArrayList();
                for (CrmChargeUserEsVo chargeUser : chargeUsers) {
                    CrmChargeUserVo userVo = BeanUtil.copyProperties(chargeUser, CrmChargeUserVo.class, "followedUpReasonI18n");
                    userVo.setRealName(chargeUser.getUserName());
                    crmChargeUserVos.add(userVo);
                }
                crmCustomerListVo.setChargeUsers(crmChargeUserVos);
                // 设置部门id
                List<CrmCustomerDeptEsVo> depts = s.getContent().getDepts();
                if (CollUtil.isNotEmpty(depts)) {
                    crmCustomerListVo.setDeptIds(depts.stream().filter(Objects::nonNull).map(CrmCustomerDeptEsVo::getDeptId).toList());
                }
            }
            return crmCustomerListVo;
        }).toList();
        Page<CrmCustomerConflictPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize(), searchHits.getTotalHits());
        page.setRecords(list);
        // 设置参数
        setPageData(list);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 获取排序条件
     *
     * @param reqVo 查询条件
     * @return 排序条件
     */
    private List<SortBuilder<?>> getSortBuilder(CrmCustomerConflictReqVo reqVo) {
        // 如果客户id存在的话 则根据客户id进行排序
        List<SortBuilder<?>> sortBuilders = ElasticSearchSortUtil.customerIdAscSort(reqVo.getCustomerIdListSort());
        sortBuilders.addAll(ElasticSearchSortUtil.sort(reqVo.getContactDataSort(), reqVo.getCreateDateSort(), null));
        return sortBuilders;
    }

    private void setFavouriteStatus(List<CrmCustomerConflictPageVo> records) {
        List<Long> crmIds = records.stream().map(CrmCustomerConflictPageVo::getCustomerId).toList();
        if (CollUtil.isNotEmpty(crmIds)) {
            List<Long> favouriteCrmIds = crmCustomerFavouriteService.listCrmIdsByPageCrm(crmIds);
            records.forEach(i -> {
                if (favouriteCrmIds.contains(i.getCustomerId())) {
                    i.setHasFavourite(true);
                }
            });
        }
    }

    /**
     * 构建私海+or+公海的各自的查询条件
     *
     * @param boolQueryBuilder 查询条件
     */
    public void mergePageChargeUserParam(BoolQueryBuilder boolQueryBuilder, CrmCustomerConflictReqVo reqVo) {
        // 私海客户
        BoolQueryBuilder privateBoolQueryBuilder = buildMergePrivateQuery();
        // 公海客户
        BoolQueryBuilder should = QueryBuilders.boolQuery().should(privateBoolQueryBuilder);
        if (CollUtil.isEmpty(reqVo.getCustomerStatuses()) || reqVo.getCustomerStatuses().contains(CustomerStatusEnum.PUBLIC.getValue())) {
            BoolQueryBuilder openBoolQueryBuilder = buildMergeOpenQuery(reqVo);
            should.should(openBoolQueryBuilder);
        }
        boolQueryBuilder.filter(should);
    }

    /**
     * 监管客户私海客户查询下
     *
     * @return 私海客户查询
     */
    private BoolQueryBuilder buildMergePrivateQuery() {
        BoolQueryBuilder privateBoolQueryBuilder = QueryBuilders.boolQuery();
        privateBoolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", CustomerStatusEnum.NORMAL.getValue()));
        // 分管人嵌套查询
        BoolQueryBuilder chargeBboolQueryBuilder = QueryBuilders.boolQuery();
        esDataScopeService.handleDataScope(chargeBboolQueryBuilder, "", "chargeUsers.userId");
        // 如果没有查询条件则不拼接，如果有再拼接
        if (chargeBboolQueryBuilder.hasClauses()) {
            NestedQueryBuilder chargeUsersNestedQueryBuilder = QueryBuilders.nestedQuery("chargeUsers", chargeBboolQueryBuilder, ScoreMode.None);
            privateBoolQueryBuilder.filter(chargeUsersNestedQueryBuilder);
        }
        return privateBoolQueryBuilder;
    }

    /**
     * 冲突查询公海客户查询下
     *
     * @param reqVo 查询条件
     * @return 公海客户查询
     */
    private BoolQueryBuilder buildMergeOpenQuery(CrmCustomerConflictReqVo reqVo) {
        BoolQueryBuilder openBoolQueryBuilder = QueryBuilders.boolQuery();
        openBoolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", CustomerStatusEnum.PUBLIC.getValue()));
        List<Long> deptIds = reqVo.getDeptIds();
        if (CollUtil.isNotEmpty(deptIds)) {
            openBoolQueryBuilder.filter(QueryBuilders.nestedQuery("depts",
                    QueryBuilders.termsQuery("depts.deptId", deptIds), ScoreMode.None));
        }
        return openBoolQueryBuilder;
    }

    /**
     * 设置信息
     *
     * @param records 数据
     */
    private void setPageData(List<CrmCustomerConflictPageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        // 设置部门名称
        setDeptName(records);
        // 设置成交状态
        setDealStatusName(records);
        // 设置所属位置
        Locale locale = UserLocaleContextHolder.getLocale();
        records.forEach(r -> {
            if (Objects.nonNull(r.getRecycleType()) && r.getRecycleType() > 0) {
                r.setCustomerStatus(CustomerStatusEnum.RECYCLE.getValue());
            }
            r.setPosition(i18nConverter.convertConstant(CustomerStatusEnum.getI18nKey(r.getCustomerStatus()), locale));
        });
        // 设置客户标签
        setCustomerTags(records);
        // 设置客户详情
        setCrmDetail(records);
    }

    /**
     * 设置成交状态名称
     *
     * @param records 客户列表页数据
     */
    private void setDealStatusName(List<CrmCustomerConflictPageVo> records) {
        Map<String, String> resultMap =
                DictUtils.selectDictByType(DictDataEnum.CRM_DEAL_STATUS.getDictType());
        records.forEach(o -> o.setDealStatusName(
                resultMap.getOrDefault(o.getDealStatus(), StringUtil.EMPTY_STRING))
        );
    }

    /**
     * 设置客户列表所属团队 当前组织的第一个团队名称
     *
     * @param records 客户分页列表数据
     */
    private void setDeptName(List<CrmCustomerConflictPageVo> records) {
        Set<List<CrmChargeUserVo>> users = records.stream()
                .filter(o -> Objects.equals(CustomerStatusEnum.NORMAL.getValue(), o.getCustomerStatus()))
                .map(CrmCustomerConflictPageVo::getChargeUsers)
                .collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(users)) {
            // 获取团队所有用户信息
            Set<Long> userIds = new HashSet<>();
            for (List<CrmChargeUserVo> userList : users) {
                if (CollUtil.isEmpty(userList)) {
                    continue;
                }
                userIds.addAll(userList.stream().map(CrmChargeUserVo::getUserId).toList());
            }

            // 获取用户对应的团队信息
            List<SysUserDeptRespVo> userDeptResps =
                    sysDeptService.getUserDeptByUserIds(SecurityUtil.getUser().getOrgId(), userIds);
            Map<Long, List<SysDept>> userDeptMap =
                    userDeptResps.stream().collect(
                            Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts));
            dealData(records, userDeptMap);
        }

        Set<List<Long>> openSeaDeptIds = records.stream()
                .filter(o -> Objects.equals(CustomerStatusEnum.PUBLIC.getValue(), o.getCustomerStatus())
                        && CollUtil.isNotEmpty(o.getDeptIds()))
                .map(CrmCustomerConflictPageVo::getDeptIds)
                .collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(openSeaDeptIds)) {
            Set<Long> deptIds = openSeaDeptIds.stream().filter(CollUtil::isNotEmpty).flatMap(Collection::stream).collect(Collectors.toSet());
            List<SysDept> deptList = sysDeptService.listByIds(deptIds);
            dealOpenSeaData(records, deptList);

        }
    }

    private void dealOpenSeaData(List<CrmCustomerConflictPageVo> records, List<SysDept> deptList) {
        for (CrmCustomerConflictPageVo r : records) {
            if (!Objects.equals(CustomerStatusEnum.PUBLIC.getValue(), r.getCustomerStatus())
                    || CollUtil.isEmpty(r.getDeptIds())) {
                continue;
            }
            r.setTeamName(CollUtil.join(deptList.stream().filter(dept -> r.getDeptIds().contains(dept.getDeptId())).map(SysDept::getDeptName).toList(), ","));
        }
    }

    /**
     * 设置参数
     *
     * @param pageQueryParam 参数
     */
    public NativeSearchQueryBuilder setBoolQueryParam(CrmCustomerConflictReqVo pageQueryParam) {
        NativeSearchQueryBuilder nativeSearchQueryBuilder = new NativeSearchQueryBuilder();
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();
        // 组织 + 租户id
        ElasticSearchParamUtil.queryBaseOrg(boolQueryBuilder, pageQueryParam.getOrgId(), pageQueryParam.getTenantId());
        // 根据客户id搜索
        if (CollUtil.isNotEmpty(pageQueryParam.getCustomerIds())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("customerId", pageQueryParam.getCustomerIds()));
            return nativeSearchQueryBuilder.withQuery(boolQueryBuilder);
        }

        // 日期查询
        if (Objects.nonNull(pageQueryParam.getStartDate())) {
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("createTime", pageQueryParam.getStartDate()));
        }

        // 日期查询
        if (Objects.nonNull(pageQueryParam.getEndDate())) {
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("createTime", DateUtils.addDays(pageQueryParam.getEndDate(), NumberConstants.ONE)));
        }

        // 成交状态查询
        if (CollUtil.isNotEmpty(pageQueryParam.getDealStatusList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("dealStatus", pageQueryParam.getDealStatusList()));
        }

        // 跟进状态查询
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getTraceStatusList(), CrmCustomerBaseEsVo::getTraceStatusName);

        // 客户等级状态查询
        if (CollUtil.isNotEmpty(pageQueryParam.getCustomerLevelList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("customerLevel", pageQueryParam.getCustomerLevelList()));
        }

        // 客户所在位置0:私海，1:公海，2:静默客户，3:黑名单
        if (CollUtil.isNotEmpty(pageQueryParam.getCustomerStatuses()) && CollUtil.isNotEmpty(pageQueryParam.getRecycleTypes())) {
            BoolQueryBuilder customerAndRecycleBuilder = QueryBuilders.boolQuery();
            BoolQueryBuilder customerStatusBuilder = QueryBuilders.boolQuery();
            customerStatusBuilder.must(QueryBuilders.termsQuery("customerStatus", pageQueryParam.getCustomerStatuses()));
            customerStatusBuilder.must(QueryBuilders.termQuery("recycleType", RecycleTypeEnum.NORMAL.getType()));
            customerAndRecycleBuilder.should(customerStatusBuilder);
            customerAndRecycleBuilder.should(QueryBuilders.termsQuery("recycleType", pageQueryParam.getRecycleTypes()));
            boolQueryBuilder.filter(customerAndRecycleBuilder);
        } else if (CollUtil.isNotEmpty(pageQueryParam.getCustomerStatuses())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("customerStatus", pageQueryParam.getCustomerStatuses()));
            // 不在回收站
            boolQueryBuilder.filter(QueryBuilders.termQuery("recycleType", RecycleTypeEnum.NORMAL.getType()));
        } else if (CollUtil.isNotEmpty(pageQueryParam.getRecycleTypes())) {
            // 回收站
            boolQueryBuilder.filter(QueryBuilders.termsQuery("recycleType", pageQueryParam.getRecycleTypes()));
        }

        // 客户类型
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getCustomerTypeList(), CrmCustomerBaseEsVo::getCustomerTypeName);

        // 业务类型
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getBusinessTypeList(), CrmCustomerBaseEsVo::getBusinessTypeName);

        // 客户来源
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getCustomerSourceList(), CrmCustomerBaseEsVo::getCustomerSourceName);

        // 监管客户
        if (Objects.nonNull(pageQueryParam.getHasSupervise())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("hasSupervise", pageQueryParam.getHasSupervise()));
        }

        // 红旗客户
        if (Objects.nonNull(pageQueryParam.getHasRed())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("hasRed", pageQueryParam.getHasRed()));
        }

        // 列表页文本框搜索
        if (StringUtils.isNotBlank(pageQueryParam.getSearchField())
                && StringUtils.isNotBlank(pageQueryParam.getSearchListKey())) {
            // 指定字段搜索（searchField + exactMatch）
            searchFieldParam(boolQueryBuilder, pageQueryParam);
        } else {
            // 客户编码、客户名称、客户简称、联系人、公司网址、公司总机、证件号码、固定座机、联系电话、联系邮箱、备用邮箱、WhatsApp、alitm、 QQ, 微信
            searchListKeyParam(boolQueryBuilder, pageQueryParam.getSearchListKey());
        }

        // 打开页面数据检索
        // 客户编码、客户名称、联系人、联系邮箱、备用邮箱
        keywordParam(boolQueryBuilder, pageQueryParam);
        return nativeSearchQueryBuilder.withQuery(boolQueryBuilder);
    }

    /**
     * 构建私海+or+公海+or+静默客户的各自的查询条件
     *
     * @param boolQueryBuilder 查询条件
     */
    public void chargeUserParam(BoolQueryBuilder boolQueryBuilder, CrmCustomerConflictReqVo reqVo) {
        // 私海客户
        BoolQueryBuilder privateBoolQueryBuilder = buildMergePrivateQuery(reqVo);
        // 公海客户
        BoolQueryBuilder openBoolQueryBuilder = buildOpenQuery(reqVo);
        BoolQueryBuilder should = QueryBuilders.boolQuery();
        if (privateBoolQueryBuilder.hasClauses()) {
            should.should(privateBoolQueryBuilder);
        }
        if (openBoolQueryBuilder.hasClauses()) {
            should.should(openBoolQueryBuilder);
        }

        if ((CollUtil.isEmpty(reqVo.getUserIds()) || CollUtil.isNotEmpty(reqVo.getUserIds()) && reqVo.getUserIds().contains(NullDefaultConstants.NULL_LONG))
                || (CollUtil.isEmpty(reqVo.getDeptIds()) || CollUtil.isNotEmpty(reqVo.getDeptIds()) && reqVo.getDeptIds().contains(NullDefaultConstants.NULL_LONG))) {
            BoolQueryBuilder otherBoolQueryBuilder = QueryBuilders.boolQuery();
            otherBoolQueryBuilder.filter(QueryBuilders.termsQuery("customerStatus", Arrays.asList(CustomerStatusEnum.CUSTOMER_POOL.getValue(), CustomerStatusEnum.BLACK_LIST.getValue())));
            should.should(otherBoolQueryBuilder);
        }

        if (should.hasClauses()) {
            should.minimumShouldMatch(NumberConstants.ONE);
            boolQueryBuilder.filter(should);
        }
    }

    private BoolQueryBuilder buildOpenQuery(CrmCustomerConflictReqVo reqVo) {
        BoolQueryBuilder openBoolQueryBuilder = QueryBuilders.boolQuery();
        // 存在分管人查询且不包含空的情况下,不查公海客户
        if (CollUtil.isNotEmpty(reqVo.getUserIds()) && !reqVo.getUserIds().contains(NullDefaultConstants.NULL_LONG)) {
            return openBoolQueryBuilder;
        }
        openBoolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ONE));
        // 部门
        ElasticSearchFunnelUtil.collNullNestedLongHandler(openBoolQueryBuilder,
                reqVo.getDeptIds(), CrmEsConstant.CUSTOMER_DEPT, CrmEsConstant.CUSTOMER_DEPT_FIELD_NAME);
        return openBoolQueryBuilder;
    }

    /**
     * 私海客户
     *
     * @return {@link BoolQueryBuilder }
     */
    public BoolQueryBuilder buildMergePrivateQuery(CrmCustomerConflictReqVo reqVo) {
        // 根据用户以及部门的漏斗筛选
        List<Long> chargeUserIds = reqVo.getUserIds();
        BoolQueryBuilder privateBoolQueryBuilder = QueryBuilders.boolQuery();
        privateBoolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ZERO));
        if (CollUtil.isNotEmpty(chargeUserIds)) {
            BoolQueryBuilder chargeBboolQueryBuilder = QueryBuilders.boolQuery();
            NestedQueryBuilder chargeUsersNestedQueryBuilder = QueryBuilders.nestedQuery("chargeUsers", chargeBboolQueryBuilder, ScoreMode.None);
            chargeBboolQueryBuilder.filter(QueryBuilders.termsQuery("chargeUsers.userId", chargeUserIds));
            privateBoolQueryBuilder.filter(chargeUsersNestedQueryBuilder);
        }
        return privateBoolQueryBuilder;
    }

    /**
     * 按指定字段搜索（searchField + exactMatch），与 MySQL 端 searchFieldSql 保持一致
     *
     * @param builder        查询条件
     * @param pageQueryParam 查询参数
     */
    private void searchFieldParam(BoolQueryBuilder builder, CrmCustomerConflictReqVo pageQueryParam) {
        String searchField = pageQueryParam.getSearchField();
        String searchKey = pageQueryParam.getSearchListKey();
        boolean exact = Boolean.TRUE.equals(pageQueryParam.getExactMatch());

        switch (searchField) {
            case "CUSTOMER_CODE":
                builder.must(exact
                        ? QueryBuilders.termQuery("customerCode", searchKey)
                        : ElasticSearchParamUtil.queryLike("customerCode", searchKey));
                break;
            case "CUSTOMER_NAME":
                builder.must(exact
                        ? QueryBuilders.termQuery("customerName.keyword", searchKey)
                        : ElasticSearchParamUtil.queryAnalyzerWildcard("customerName", searchKey));
                break;
            case "CUSTOMER_SHORT_NAME":
                builder.must(exact
                        ? QueryBuilders.termQuery("customerShortName.keyword", searchKey)
                        : ElasticSearchParamUtil.queryAnalyzerWildcard("customerShortName", searchKey));
                break;
            case "WEBSITE":
                builder.must(exact
                        ? QueryBuilders.termQuery("websiteClean", searchKey)
                        : ElasticSearchParamUtil.queryLike("website", searchKey));
                break;
            case "TELEPHONE":
                builder.must(exact
                        ? QueryBuilders.termQuery("telephone", searchKey)
                        : ElasticSearchParamUtil.queryLike("telephone", searchKey));
                break;
            case "CERTIFICATES_NO":
                builder.must(exact
                        ? QueryBuilders.termQuery("certificatesNo", searchKey)
                        : ElasticSearchParamUtil.queryLike("certificatesNo", searchKey));
                break;
            case "REMARKS":
                builder.must(exact
                        ? QueryBuilders.termQuery("remarks", searchKey)
                        : ElasticSearchParamUtil.queryLike("remarks", searchKey));
                break;
            case "CONTACT_NAME":
                builder.must(QueryBuilders.nestedQuery("contacts",
                        exact
                                ? QueryBuilders.termQuery("contacts.contactName.keyword", searchKey)
                                : ElasticSearchParamUtil.queryAnalyzerWildcard("contacts.contactName", searchKey),
                        ScoreMode.None));
                break;
            case "COMMON_MAIL":
                builder.must(QueryBuilders.nestedQuery("contacts",
                        exact
                                ? QueryBuilders.termQuery("contacts.commonMail", searchKey)
                                : ElasticSearchParamUtil.queryLike("contacts.commonMail", searchKey),
                        ScoreMode.None));
                break;
            case "ALTERNATIVE_MAIL":
                builder.must(QueryBuilders.nestedQuery("contacts",
                        exact
                                ? QueryBuilders.termQuery("contacts.alternativeMail", searchKey)
                                : ElasticSearchParamUtil.queryLike("contacts.alternativeMail", searchKey),
                        ScoreMode.None));
                break;
            case ContactTypeCodeConstants.PHONE:
            case ContactTypeCodeConstants.LANDLINE_PHONE:
            case ContactTypeCodeConstants.WORK_PHONE:
                // 电话类：搜索关键词已在入口层统一清洗，直接匹配 cleanValue
                builder.must(buildContactTypeFieldQuery(searchField, "contacts.contactTypeFiledValues.cleanValue", searchKey, exact));
                break;
            case ContactTypeCodeConstants.WHATSAPP:
            case ContactTypeCodeConstants.WECHAT:
            case ContactTypeCodeConstants.TRADE_MANAGER:
            case ContactTypeCodeConstants.QQ:
                // 非电话类：精确用 value 的 term，模糊用 value 的 wildcard
                builder.must(buildContactTypeFieldQuery(searchField, "contacts.contactTypeFiledValues.value", searchKey, exact));
                break;
            default:
                // 未知字段 fallback 到全字段模糊搜索
                searchListKeyParam(builder, searchKey);
                break;
        }
    }

    /**
     * 构建联系方式嵌套查询（contacts.contactTypeFiledValues）
     *
     * @param contactTypeCode 联系方式类型编码
     * @param valueField      值字段路径（cleanValue 或 value）
     * @param searchKey       搜索关键词
     * @param exact           是否精确匹配
     * @return 嵌套查询
     */
    private QueryBuilder buildContactTypeFieldQuery(String contactTypeCode, String valueField,
                                                    String searchKey, boolean exact) {
        BoolQueryBuilder innerQuery = QueryBuilders.boolQuery()
                .must(QueryBuilders.termQuery("contacts.contactTypeFiledValues.contactTypeCode", contactTypeCode))
                .must(exact
                        ? QueryBuilders.termQuery(valueField, searchKey)
                        : ElasticSearchParamUtil.queryLike(valueField, searchKey));
        return QueryBuilders.nestedQuery("contacts.contactTypeFiledValues", innerQuery, ScoreMode.None);
    }

    /**
     * 客户编码、客户名称、客户简称、联系人、公司网址、公司总机、证件号码、固定座机、联系电话、工作电话、联系邮箱、备用邮箱、WhatsApp、alitm、 QQ
     *
     * @param builder       查询条件
     * @param searchListKey 查询参数
     */
    private void searchListKeyParam(BoolQueryBuilder builder, String searchListKey) {
        if (StringUtils.isBlank(searchListKey)) {
            return;
        }
        BoolQueryBuilder searchListBuilder = QueryBuilders.boolQuery();
        searchListBuilder.should(ElasticSearchParamUtil.queryLike("customerCode", searchListKey));
        searchListBuilder.should(ElasticSearchParamUtil.queryAnalyzer("customerName", searchListKey));
        searchListBuilder.should(ElasticSearchParamUtil.queryAnalyzerWildcard("customerName", searchListKey));
        searchListBuilder.should(ElasticSearchParamUtil.queryAnalyzer("customerShortName", searchListKey));
        searchListBuilder.should(ElasticSearchParamUtil.queryAnalyzerWildcard("customerShortName", searchListKey));

        searchListBuilder.should(ElasticSearchParamUtil.queryLike("website", searchListKey));
        searchListBuilder.should(ElasticSearchParamUtil.queryLike("telephone", searchListKey));
        searchListBuilder.should(ElasticSearchParamUtil.queryLike("certificatesNo", searchListKey));
        searchListBuilder.should(ElasticSearchParamUtil.queryLike("remarks", searchListKey));

        searchListBuilder.should(QueryBuilders.nestedQuery("contacts.contactTypeFiledValues",
                QueryBuilders.boolQuery()
                        .must(QueryBuilders.termsQuery("contacts.contactTypeFiledValues.contactTypeCode",
                                ContactTypeCodeConstants.LANDLINE_PHONE, ContactTypeCodeConstants.PHONE,
                                ContactTypeCodeConstants.WORK_PHONE))
                        .must(ElasticSearchParamUtil.queryLike("contacts.contactTypeFiledValues.cleanValue",
                                searchListKey)), ScoreMode.None));
        searchListBuilder.should(QueryBuilders.nestedQuery("contacts.contactTypeFiledValues", QueryBuilders.boolQuery()
                .must(QueryBuilders.termsQuery("contacts.contactTypeFiledValues.contactTypeCode",
                        ContactTypeCodeConstants.WHATSAPP, ContactTypeCodeConstants.TRADE_MANAGER,
                        ContactTypeCodeConstants.QQ, ContactTypeCodeConstants.WECHAT))
                .must(ElasticSearchParamUtil.queryLike("contacts.contactTypeFiledValues.value",
                        searchListKey)), ScoreMode.None));

        searchListBuilder.should(QueryBuilders.nestedQuery("contacts",
                QueryBuilders.boolQuery()
                        .should(ElasticSearchParamUtil.queryAnalyzer("contacts.contactName", searchListKey))
                        .should(ElasticSearchParamUtil.queryAnalyzerWildcard("contacts.contactName", searchListKey))
                        .should(ElasticSearchParamUtil.queryLike("contacts.commonMail", searchListKey))
                        .should(ElasticSearchParamUtil.queryLike("contacts.alternativeMail", searchListKey)),
                ScoreMode.None));

        // 至少一个条件匹配
        searchListBuilder.minimumShouldMatch(1);
        builder.must(searchListBuilder);
    }

    /**
     * 打开页面数据检索
     * 客户编码、客户名称、联系人、联系邮箱、备用邮箱
     *
     * @param builder 检索条件
     * @param reqVo   请求参数
     */
    private void keywordParam(BoolQueryBuilder builder, CrmCustomerConflictReqVo reqVo) {
        if (StringUtils.isBlank(reqVo.getKeyword())) {
            return;
        }

        BoolQueryBuilder keywordBuilder = QueryBuilders.boolQuery();
        keywordBuilder.should(ElasticSearchParamUtil.queryLike("customerCode", reqVo.getKeyword()));
        keywordBuilder.should(ElasticSearchParamUtil.queryAnalyzer("customerName", reqVo.getKeyword()));
        keywordBuilder.should(ElasticSearchParamUtil.queryAnalyzerWildcard("customerName", reqVo.getKeyword()));

        keywordBuilder.should(QueryBuilders.nestedQuery("contacts",
                QueryBuilders.boolQuery()
                        .should(ElasticSearchParamUtil.queryAnalyzer("contacts.contactName", reqVo.getKeyword()))
                        .should(ElasticSearchParamUtil.queryAnalyzerWildcard("contacts.contactName", reqVo.getKeyword()))
                        .should(ElasticSearchParamUtil.queryLike("contacts.commonMail", reqVo.getKeyword()))
                        .should(ElasticSearchParamUtil.queryLike("contacts.alternativeMail", reqVo.getKeyword())),
                ScoreMode.None));
        // 至少一个条件匹配
        keywordBuilder.minimumShouldMatch(1);
        builder.must(keywordBuilder);
    }

    private void setCustomerTags(List<CrmCustomerConflictPageVo> crmCustomerListVoPage) {
        List<Long> customerIds = crmCustomerListVoPage.stream().map(CrmCustomerConflictPageVo::getCustomerId).toList();
        List<CrmCustomerTag> crmCustomerTags = crmCustomerTagService.getCustomerTagsByCustomerIds(customerIds);
        if (CollUtil.isEmpty(crmCustomerTags)) {
            return;
        }
        Map<Long, List<CrmCustomerTag>> customerTagMap = crmCustomerTags.stream()
                .collect(Collectors.groupingBy(CrmCustomerTag::getCustomerId));
        for (CrmCustomerConflictPageVo crmCustomerListVo : crmCustomerListVoPage) {
            if (customerTagMap.containsKey(crmCustomerListVo.getCustomerId())) {
                crmCustomerListVo.setCustomerTags(customerTagMap.get(crmCustomerListVo.getCustomerId()));
            }
        }
    }

    /**
     * 设置客户详情
     *
     * @param crmCustomerListVoPage 客户列表
     */
    public void setCrmDetail(List<CrmCustomerConflictPageVo> crmCustomerListVoPage) {
        if (!LangEnum.localLanguage(UserLocaleContextHolder.getLocale().getLanguage())) {
            for (CrmCustomerConflictPageVo crmCustomerConflictPageVo : crmCustomerListVoPage) {
                crmCustomerConflictPageVo.setCountryName(crmCustomerConflictPageVo.getCountryNameEn());
            }
        }
    }

}
