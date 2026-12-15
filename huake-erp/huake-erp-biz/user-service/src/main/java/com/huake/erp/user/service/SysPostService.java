package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.exceptions.UtilException;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.HrOperationRecord;
import com.huake.erp.hr.entity.scheme.PerfSchemeExamCandidate;
import com.huake.erp.hr.vo.req.SysPostModifyFieldVo;
import com.huake.erp.model.base.constants.AdminConstants;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysCodeRuleBill;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.annotation.HrOperationLog;
import com.huake.erp.user.dao.SysPostDeptMapper;
import com.huake.erp.user.dao.SysPostMapper;
import com.huake.erp.user.dao.SysUserPostMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysPostDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserPost;
import com.huake.erp.user.enums.HrModuleTypeEnum;
import com.huake.erp.user.vo.req.SysPostEditVo;
import com.huake.erp.user.vo.req.SysPostFindUserReqVo;
import com.huake.erp.user.vo.req.SysPostHrEnableOrDisableVo;
import com.huake.erp.user.vo.req.SysPostHrSaveVo;
import com.huake.erp.user.vo.req.SysPostReqVo;
import com.huake.erp.user.vo.resp.OrgTreeNode;
import com.huake.erp.user.vo.resp.SysOrgTreeVo;
import com.huake.erp.user.vo.resp.SysPostUserRespVo;
import com.huake.erp.user.vo.resp.SysPostVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.framework.AopContext;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 岗位表(SysPost)表服务实现类
 *
 * @author sunxk
 * @since 2022-12-26
 */
@Slf4j
@Service
public class SysPostService extends ServiceImpl<SysPostMapper, SysPost> {

    @Resource
    private SysOrganizationService organizationService;

    @Resource
    IService<SysCodeRuleBill> codeRuleBillService = SpringUtil.getBean("codeRuleBillService");

    @Resource
    private SysPostDeptMapper postDeptMapper;

    @Resource
    private SysDeptService deptService;

    @Resource
    private SysUserPostMapper userPostMapper;

    @Resource
    IService<HrOperationRecord> hrOperationRecordService = SpringUtil.getBean("hrOperationRecordService");

    public SysPostEditVo getEditData(Long postId) {
        SysPost post = baseMapper.selectById(postId);
        if (post == null) {
            return null;
        }
        SysPostEditVo vo = new SysPostEditVo();
        vo.setPostId(post.getPostId());
        vo.setPostCode(post.getPostCode());
        vo.setPostName(post.getPostName());
        vo.setPostOuterName(post.getPostOuterName());
        vo.setPostAlias(post.getPostAlias());
        vo.setEnableName(EnableDisableEnum.getDesc(post.getPostStatus()));

        if (post.getParentId() != null && post.getParentId() != 0 && !post.getParentId().equals(AdminConstants.ROOT_ID)) {
            SysPost parent = baseMapper.selectById(post.getParentId());
            if (parent != null) {
                vo.setParentPostName(parent.getPostName());
            }
        }

        Set<SysDept> depts = postDeptMapper.getDeptByPostIds(Sets.newHashSet(postId));
        if (CollUtil.isNotEmpty(depts)) {
            String deptNames = depts.stream().map(SysDept::getDeptName).collect(Collectors.joining(","));
            vo.setDeptNames(deptNames);
        }

        if (post.getPostSeqId() != null && post.getPostSeqId() > 0) {
            try {
                Object seqService = SpringUtil.getBean("sysPostSeqService");
                Object seq = ReflectUtil.invoke(seqService, "getById", post.getPostSeqId());
                if (seq != null) {
                    String seqName = (String) ReflectUtil.invoke(seq, "getSeqName");
                    vo.setPostSeqName(seqName);
                }
            } catch (Exception e) {
                log.warn("Failed to get post seq name for edit data", e);
            }
        }
        Set<Long> allLevelIds = new HashSet<>();
        if (post.getLevelRangeStartId() != null) {
            allLevelIds.add(post.getLevelRangeStartId());
        }
        if (post.getLevelRangeEndId() != null) {
            allLevelIds.add(post.getLevelRangeEndId());
        }
        Map<Long, String> levelNameMap = new HashMap<>();
        if (CollUtil.isNotEmpty(allLevelIds)) {
            List<DownListVo> levelNames = baseMapper.batchGetLevelNames(new ArrayList<>(allLevelIds));
            if (CollUtil.isNotEmpty(levelNames)) {
                levelNameMap = levelNames.stream().collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (v1, v2) -> v1));
            }
        }
        String levelStart = levelNameMap.getOrDefault(post.getLevelRangeStartId(), null);
        String levelEnd = levelNameMap.getOrDefault(post.getLevelRangeEndId(), null);
        if (CharSequenceUtil.isNotBlank(levelStart) || CharSequenceUtil.isNotBlank(levelEnd)) {
            vo.setLevelRange(levelStart + " - " + levelEnd);
        }
        return vo;
    }

    /**
     * 通过ID查询单条数据
     *
     * @param postId 主键
     * @return 实例对象
     */
    @Cacheable(cacheNames = "post:queryById", unless = "#result == null")
    public SysPostVo queryById(Long postId) {
        return this.baseMapper.queryById(postId);
    }

    /**
     * 分页查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @Cacheable(cacheNames = "post:getPage", unless = "#result.data == null || #result.data.size == 0")
    public BaseResult<Page<SysPostVo>> getPage(SysPostReqVo reqVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(orgId);
        }
        Page<SysPostVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<SysPostVo> iPage = baseMapper.getList(page, reqVo);
        List<SysPostVo> records = iPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            Set<Long> postIds = records.stream().map(SysPostVo::getPostId).collect(Collectors.toSet());
            Set<SysDept> deptList = postDeptMapper.getDeptByPostIds(postIds);
            List<SysPostDept> postDeptList = postDeptMapper.selectList(new LambdaQueryWrapper<SysPostDept>()
                    .in(SysPostDept::getPostId, postIds)
                    .eq(SysPostDept::getOrgId, orgId));
            Map<Long, List<SysPostDept>> postDeptMap =
                    postDeptList.stream().collect(Collectors.groupingBy(SysPostDept::getPostId));
            Map<Long, SysDept> deptMap = deptList.stream()
                    .collect(Collectors.toMap(SysDept::getDeptId, Function.identity(), (k1, k2) -> k1));
            if (CollUtil.isNotEmpty(postDeptMap) && CollUtil.isNotEmpty(deptMap)) {
                records.forEach(i -> {
                    List<SysDept> resultDeptList = new LinkedList<>();
                    List<SysPostDept> deptsByPostId = postDeptMap.get(i.getPostId());
                    if (CollUtil.isEmpty(deptsByPostId)) {
                        return;
                    }
                    deptsByPostId.forEach(e -> {
                        SysDept sysDept = deptMap.get(e.getDeptId());
                        // 只把非空部门加入列表，过滤null
                        if (sysDept != null) {
                            resultDeptList.add(sysDept);
                        }
                    });
                    i.setDeptList(resultDeptList);
                });
            }
        }
        return BaseResult.ofSuccess(iPage);
    }


    /**
     * 列表
     *
     * @return 组织列表
     */
    @Cacheable(cacheNames = "post:getList", unless = "#result?.size() == 0")
    public List<SysPostVo> getList(SysPostReqVo reqVo) {
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        }
        return baseMapper.getList(reqVo);
    }

    /**
     * 岗位树
     *
     * @return SysOrgTreeVo
     */
    @Cacheable(cacheNames = "post:postTree", keyGenerator = "userIdSimpleKeyGenerator",
            unless = "#result.data == null || #result.data.size == 0")
    public BaseResult<List<SysOrgTreeVo>> postTree() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysOrgTreeVo> sysOrgTreeVos = Lists.newArrayList();
        List<OrgTreeNode> treeNodes = baseMapper.selectPosts(user.getOrgId());
        if (CollUtil.isNotEmpty(treeNodes)) {
            SysOrgTreeVo treeVo = new SysOrgTreeVo();
            treeVo.setNodes(treeNodes);
            sysOrgTreeVos.add(treeVo);
        }
        sysOrgTreeVos.addAll(organizationService.buildOrgTree(baseMapper.postTree(), Boolean.FALSE));
        return BaseResult.ofSuccess(sysOrgTreeVos);
    }

    /**
     * 新增数据
     *
     * @param sysPost 实例对象
     * @return 实例对象
     */
    @CacheEvict(cacheNames = "post", allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> insert(SysPost sysPost) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(sysPost.getOrgId())) {
            sysPost.setOrgId(user.getOrgId());
        }
        Integer postStatus = sysPost.getPostStatus();
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(postStatus))) {
            return BaseResult.ofFail(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }

        // 校验岗位名称是否存在（同序列下）
        SysPost one = super.getOne(new LambdaQueryWrapper<SysPost>()
                .eq(SysPost::getOrgId, sysPost.getOrgId())
                .eq(SysPost::getPostName, sysPost.getPostName())
                .eq(SysPost::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (one != null) {
            return BaseResult.ofFail(AdminErrorCode.POST_NAME_EXIST);
        }

        if (Objects.isNull(sysPost.getParentId())) {
            sysPost.setParentId(AdminConstants.ROOT_ID);
        }

        // 校验并设置岗位编码
        sysPost.setPostId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.POST, BizSourceBillTypeEnum.ORG_POST, sysPost.getPostId(),
                sysPost.getPostCode(), sysPost.getOrgId(), user.getTenantId());
        try {
            sysPost.setPostCode(ReflectUtil.invoke(codeRuleBillService, "getCodeAndValidRepeat", paramVo));
        } catch (UtilException e) {
            if (e.getCause().getCause() != null) {
                Throwable cause = e.getCause().getCause();
                if (cause instanceof ServiceException se) {
                    throw se;
                }
            }
            throw new ServiceException(CommonErrorCode.CODE_RULE_GENERATE_ERROR, e);
        }
        if (Boolean.TRUE.equals(user.getIsTenantAdmin())) {
            sysPost.setCreateBy(CommonConstants.TENANT_CREATE_BY);
        }
        int result = baseMapper.insert(sysPost);

        // 保存岗位和部门关联关系
        if (result > 0) {
            if (CollUtil.isNotEmpty(sysPost.getDeptIds())) {
                List<SysPostDept> list = Lists.newArrayList();
                sysPost.getDeptIds().forEach(deptId -> {
                    SysPostDept postDept = new SysPostDept();
                    postDept.setOrgId(sysPost.getOrgId());
                    postDept.setTenantId(sysPost.getTenantId());
                    postDept.setPostId(sysPost.getPostId());
                    postDept.setDeptId(deptId);
                    list.add(postDept);
                });
                postDeptMapper.insertPostDept(list);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * HR专用-新建岗位
     * 切面自动记录操作日志：moduleId 取 result.data(postId)，moduleCode 取 @HrModuleCode
     *
     * @param saveVo 岗位保存VO(HR专用)
     * @return 新增的岗位ID
     */
    @CacheEvict(cacheNames = "post", allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    @HrOperationLog(operateType = OperateTypeEnum.ADD, moduleType = HrModuleTypeEnum.POST)
    public BaseResult<Long> hrInsert(SysPostHrSaveVo saveVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        SysPost sysPost = new SysPost();
        sysPost.setOrgId(user.getOrgId());
        sysPost.setPostName(saveVo.getPostName());
        sysPost.setPostEnName(saveVo.getPostEnName());
        sysPost.setPostOuterName(saveVo.getPostOuterName());
        sysPost.setPostAlias(saveVo.getPostAlias());
        sysPost.setPostStatus(saveVo.getPostStatus());
        sysPost.setPostSeqId(saveVo.getPostSeqId());
        sysPost.setLevelRangeStartId(saveVo.getLevelRangeStartId());
        sysPost.setLevelRangeEndId(saveVo.getLevelRangeEndId());
        sysPost.setDeptIds(saveVo.getDeptIds());
        sysPost.setParentId(saveVo.getParentId());

        Integer postStatus = sysPost.getPostStatus();
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(postStatus))) {
            return BaseResult.ofFail(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }

        // 校验同序列下岗位名称唯一
        LambdaQueryWrapper<SysPost> queryWrapper = new LambdaQueryWrapper<SysPost>()
                .eq(SysPost::getOrgId, sysPost.getOrgId())
                .eq(SysPost::getPostName, sysPost.getPostName())
                .eq(SysPost::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        SysPost one = super.getOne(queryWrapper);
        if (one != null) {
            return BaseResult.ofFail(AdminErrorCode.POST_NAME_EXIST);
        }

        if (Objects.isNull(sysPost.getParentId())) {
            sysPost.setParentId(AdminConstants.ROOT_ID);
        }

        // 生成 ID & 编码
        sysPost.setPostId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.POST, BizSourceBillTypeEnum.ORG_POST,
                sysPost.getPostId(), saveVo.getPostCode(), sysPost.getOrgId(), user.getTenantId());
        try {
            sysPost.setPostCode(ReflectUtil.invoke(codeRuleBillService, "getCodeAndValidRepeat", paramVo));
        } catch (UtilException e) {
            if (e.getCause() != null && e.getCause().getCause() != null) {
                Throwable cause = e.getCause().getCause();
                if (cause instanceof ServiceException se) {
                    throw se;
                }
            }
            throw new ServiceException(CommonErrorCode.CODE_RULE_GENERATE_ERROR, e);
        }

        if (Boolean.TRUE.equals(user.getIsTenantAdmin())) {
            sysPost.setCreateBy(CommonConstants.TENANT_CREATE_BY);
        }

        // 回填 SaveVo（供切面异步线程读取）
        saveVo.setPostCode(sysPost.getPostCode());
        saveVo.setPostId(sysPost.getPostId());

        int result = baseMapper.insert(sysPost);

        // 保存岗位-部门关联
        if (result > 0 && CollUtil.isNotEmpty(sysPost.getDeptIds())) {
            List<SysPostDept> list = Lists.newArrayList();
            sysPost.getDeptIds().forEach(deptId -> {
                SysPostDept postDept = new SysPostDept();
                postDept.setOrgId(sysPost.getOrgId());
                postDept.setTenantId(sysPost.getTenantId());
                postDept.setPostId(sysPost.getPostId());
                postDept.setDeptId(deptId);
                list.add(postDept);
            });
            postDeptMapper.insertPostDept(list);
        }
        return BaseResult.ofSuccess(sysPost.getPostId());
    }

    /**
     * HR专用-编辑岗位
     * 切面自动记录操作日志 + diff 比对（beanClass=SysPostService, method=getEditData）
     *
     * @param saveVo 岗位保存VO(HR专用)
     * @return 岗位ID
     */
    @CacheEvict(cacheNames = "post", allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    @HrOperationLog(operateType = OperateTypeEnum.EDIT, moduleType = HrModuleTypeEnum.POST, beanClass = SysPostService.class, method = "getEditData")
    public BaseResult<Long> hrUpdate(SysPostHrSaveVo saveVo) {
        Long postId = saveVo.getPostId();
        if (postId == null) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }

        SysPost dbPost = baseMapper.selectById(postId);
        if (dbPost == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }

        if (Objects.equals(postId, saveVo.getParentId())) {
            return BaseResult.ofFail(AdminErrorCode.POST_ID_INVALID);
        }

        Integer postStatus = saveVo.getPostStatus();
        if (postStatus != null && Boolean.FALSE.equals(EnableDisableEnum.checkValue(postStatus))) {
            return BaseResult.ofFail(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }

        // 校验同序列下岗位名称唯一（排除自身）
        LambdaQueryWrapper<SysPost> queryWrapper = new LambdaQueryWrapper<SysPost>()
                .eq(SysPost::getOrgId, dbPost.getOrgId())
                .ne(SysPost::getPostId, postId)
                .eq(SysPost::getPostName, saveVo.getPostName())
                .eq(SysPost::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        SysPost one = super.getOne(queryWrapper);
        if (one != null) {
            return BaseResult.ofFail(AdminErrorCode.POST_NAME_EXIST);
        }

        // 上级岗位名称
        Long parentId = saveVo.getParentId() != null ? saveVo.getParentId() : AdminConstants.ROOT_ID;
        // 部门名称
        List<Long> deptIds = saveVo.getDeptIds();
        // ═════ 构建更新实体并执行更新 ═════
        SysPost sysPost = new SysPost();
        sysPost.setPostId(postId);
        sysPost.setPostName(saveVo.getPostName());
        sysPost.setPostEnName(saveVo.getPostEnName());
        sysPost.setPostOuterName(saveVo.getPostOuterName());
        sysPost.setPostAlias(saveVo.getPostAlias());
        if (postStatus != null) {
            sysPost.setPostStatus(postStatus);
        }
        sysPost.setPostSeqId(saveVo.getPostSeqId());
        sysPost.setLevelRangeStartId(saveVo.getLevelRangeStartId());
        sysPost.setLevelRangeEndId(saveVo.getLevelRangeEndId());
        sysPost.setParentId(parentId);

        int result = baseMapper.updateById(sysPost);

        // 同步部门关联
        if (result > 0) {
            postDeptMapper.deletePostDept(Lists.newArrayList(postId));
            if (CollUtil.isNotEmpty(deptIds)) {
                List<SysPostDept> list = Lists.newArrayList();
                for (Long deptId : deptIds) {
                    SysPostDept postDept = new SysPostDept();
                    postDept.setOrgId(dbPost.getOrgId());
                    postDept.setTenantId(dbPost.getTenantId());
                    postDept.setPostId(postId);
                    postDept.setDeptId(deptId);
                    list.add(postDept);
                }
                postDeptMapper.insertPostDept(list);
            }
        }

        return BaseResult.ofSuccess(postId);
    }


    /**
     * 修改数据
     *
     * @param sysPost 实例对象
     * @return 实例对象
     */
    @CacheEvict(cacheNames = "post", allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> update(SysPost sysPost) {
        if (Objects.equals(sysPost.getPostId(), sysPost.getParentId())) {
            return BaseResult.ofFail(AdminErrorCode.POST_ID_INVALID);
        }
        Integer postStatus = sysPost.getPostStatus();
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(postStatus))) {
            return BaseResult.ofFail(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }

        // 校验岗位名称是否存在（同序列下）
        SysPost one = super.getOne(new LambdaQueryWrapper<SysPost>()
                .eq(SysPost::getOrgId, sysPost.getOrgId())
                .ne(SysPost::getPostId, sysPost.getPostId())
                .eq(SysPost::getPostName, sysPost.getPostName())
                .eq(SysPost::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (one != null) {
            return BaseResult.ofFail(AdminErrorCode.POST_NAME_EXIST);
        }
        if (Objects.isNull(sysPost.getParentId())) {
            sysPost.setParentId(AdminConstants.ROOT_ID);
        }
        int result = this.baseMapper.updateById(sysPost);
        // 更新岗位和部门关联关系
        if (result > 0) {
            if (CollUtil.isNotEmpty(sysPost.getDeptIds())) {
                List<SysPostDept> list = Lists.newArrayList();
                sysPost.getDeptIds().forEach(deptId -> {
                    SysPostDept postDept = new SysPostDept();
                    postDept.setOrgId(sysPost.getOrgId());
                    postDept.setTenantId(sysPost.getTenantId());
                    postDept.setPostId(sysPost.getPostId());
                    postDept.setDeptId(deptId);
                    list.add(postDept);
                });
                postDeptMapper.deletePostDept(Lists.newArrayList(sysPost.getPostId()));
                postDeptMapper.insertPostDept(list);
            }
        }
        return BaseResult.ofSuccess(result);
    }


    /**
     * 通过主键删除数据
     *
     * @param idList 主键
     * @return 是否成功
     */
    @CacheEvict(cacheNames = "post", allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> deleteByIds(List<Long> idList) {
        if (CollectionUtils.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        //判断是否关联用户
        Long count = userPostMapper.selectCount(new LambdaQueryWrapper<SysUserPost>()
                .in(SysUserPost::getPostId, idList));
        if (count > 0) {
            return BaseResult.ofFail(AdminErrorCode.POST_IS_ASSOCIATED_WITH_USER);
        }
        boolean removed = super.removeBatchByIds(idList);
        if (removed) {
            postDeptMapper.deletePostDept(idList);
        }
        return BaseResult.ofSuccess(removed);
    }


    public BaseResult<Integer> checkDisable(EnableOrDisableReqVo reqVo) {
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(reqVo.getStatus()))) {
            throw new ServiceException(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }
        List<Long> idList = reqVo.getIdList();
        List<SysPost> posts = listByIds(idList);
        if (CollUtil.isEmpty(posts)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        // 禁用时判断若有启用的用户关联该岗位，则该岗位不能禁用
        if (Objects.equals(reqVo.getStatus(), EnableDisableEnum.DISABLE.getValue())) {
            List<SysUser> userList = userPostMapper.getUsersByPostIds(idList);
            // 判断是否存在启用的用户
            if (userList.stream().anyMatch(i -> Objects.equals(i.getUserStatus(), EnableDisableEnum.ENABLE.getValue()))) {
                throw new ServiceException(AdminErrorCode.POST_QUOTE_USER);
            }
        } else if (Objects.equals(reqVo.getStatus(), EnableDisableEnum.ENABLE.getValue())) {
            // 岗位启用时，校验所属部门是否正常，若不正常，则提示：请完善岗位信息！
            List<SysPostDept> sysPostDepts = postDeptMapper.selectList(new LambdaQueryWrapper<SysPostDept>()
                    .in(SysPostDept::getPostId, idList));
            if (CollUtil.isEmpty(sysPostDepts)) {
                return BaseResult.ofFail(AdminErrorCode.POST_NOT_COMPLETE);
            }
            Set<Long> deptIds = sysPostDepts.stream().map(SysPostDept::getDeptId).collect(Collectors.toSet());
            Set<SysDept> depts = postDeptMapper.getDeptByPostIds(idList.stream().collect(Collectors.toSet()));
            if (deptIds.size() != depts.size() || depts.stream().anyMatch(dept -> Objects.equals(dept.getDeptStatus(),
                    EnableDisableEnum.DISABLE.getValue())
                    || Objects.equals(dept.getDeleteFlag(), NormalDeleteEnum.DELETED.getValue()))) {
                return BaseResult.ofFail(AdminErrorCode.POST_NOT_COMPLETE);
            }
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 岗位启用|停用
     *
     * @param reqVo 启用禁用参数
     * @return int
     */
    @CacheEvict(cacheNames = {"post", "user"}, allEntries = true)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        BaseResult<Integer> result = checkDisable(reqVo);
        if (!result.isSuccess()) {
            return result;
        }
        if (Objects.equals(reqVo.getStatus(), EnableDisableEnum.DISABLE.getValue())) {
            //岗位禁用后，其关联的下级岗位，切断关联关系；
            //已禁用的子节点父节点置空
            List<SysPost> childPostIds = list(new LambdaQueryWrapper<SysPost>()
                    .in(SysPost::getParentId, reqVo.getIdList()));
            if (CollUtil.isNotEmpty(childPostIds)) {
                List<Long> childDeptIdList = childPostIds.stream().map(SysPost::getPostId).toList();
                update(new LambdaUpdateWrapper<SysPost>()
                        .set(SysPost::getParentId, NumberConstants.LONG_ZERO)
                        .in(SysPost::getPostId, childDeptIdList)
                        .eq(SysPost::getPostStatus, EnableDisableEnum.DISABLE.getValue()));
            }
            //岗位禁用后，其关联的已禁用用户，切断关联关系；
            //删除已禁用用户关联
            List<SysUser> users = userPostMapper.getUsersByPostIds(reqVo.getIdList());
            if (CollUtil.isNotEmpty(users)) {
                List<Long> userIdList = users.stream().filter(user ->
                        Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())).map(SysUser::getUserId).toList();
                if (CollUtil.isNotEmpty(userIdList)) {
                    userPostMapper.delete(new LambdaQueryWrapper<SysUserPost>()
                            .in(SysUserPost::getUserId, userIdList)
                            .in(SysUserPost::getPostId, reqVo.getIdList()));
                }
            }
        }
        return QuickSqlUtil.enableOrDisable(reqVo, this.baseMapper, "post_status");
    }

    /**
     * HR专用-批量删除岗位
     * 切面自动记录操作日志：moduleIds 取 result.data(idList)
     *
     * @return 删除的岗位ID列表
     */
    @Transactional(rollbackFor = Exception.class)
    @HrOperationLog(operateType = OperateTypeEnum.DEL, moduleType = HrModuleTypeEnum.POST, beanClass = SysPostService.class, method = "getById", codeField = "postCode", nameField = "postName")
    public BaseResult<List<Long>> hrDeleteByIds(List<Long> idList) {
        BaseResult<Boolean> result = ((SysPostService) AopContext.currentProxy()).deleteByIds(idList);
        if (!result.isSuccess()) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        return BaseResult.ofSuccess(idList);
    }

    /**
     * HR专用-岗位启用|停用
     * 切面自动记录操作日志（beanClass=SysPostService, method=getById）
     *
     * @param reqVo 岗位启用禁用VO(HR专用)
     * @return 操作的岗位ID列表
     */
    @HrOperationLog(operateType = OperateTypeEnum.EDIT, moduleType = HrModuleTypeEnum.POST, beanClass = SysPostService.class, method = "getEditData", codeField = "postCode", nameField = "postName")
    public BaseResult<List<Long>> hrEnableOrDisable(SysPostHrEnableOrDisableVo reqVo) {
        // 委托给已有 enableOrDisable 方法
        EnableOrDisableReqVo innerVo = new EnableOrDisableReqVo();
        innerVo.setIdList(reqVo.getIdList());
        innerVo.setStatus(reqVo.getStatus());
        BaseResult<Integer> result = ((SysPostService) AopContext.currentProxy()).enableOrDisable(innerVo);
        if (!result.isSuccess()) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }

        return BaseResult.ofSuccess(reqVo.getIdList());
    }


    /**
     * 根据岗位id校验岗位数据
     *
     * @param orgId   组织id
     * @param postIds 岗位id集合
     * @return 是否有误
     */
    public BaseResult<Object> checkPostIds(Long orgId, List<Long> postIds) {
        if (ObjectUtil.isNull(orgId) || CollUtil.isEmpty(postIds)) {
            return null;
        }

        List<SysPost> posts = listByIds(postIds).stream()
                .filter(post -> ObjectUtil.equals(post.getOrgId(), orgId)).toList();
        if (CollUtil.isEmpty(posts) || posts.size() != postIds.size()) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_ALL_NOT_EXIST);
        }
        return null;
    }

    /**
     * 更新用户岗位
     *
     * @param userIds  用户id集合
     * @param postIds  岗位id集合
     * @param orgId    组织id
     * @param tenantId 租户id
     */
    public void updateBatchUserPost(List<Long> userIds, List<Long> postIds, Long orgId, Long tenantId) {
        if (CollUtil.isEmpty(userIds) || CollUtil.isEmpty(postIds) || ObjectUtil.isNull(orgId)) {
            return;
        }

        // 删除当前组织的用户部门信息
        userPostMapper.deleteUsersPost(userIds, Collections.singletonList(orgId));

        // 批量新增用户岗位关系
        List<SysUserPost> insertBatch = Lists.newArrayList();
        for (Long userId : userIds) {
            for (Long postId : postIds) {
                SysUserPost userPost = new SysUserPost();
                userPost.setPostId(postId);
                userPost.setUserId(userId);
                userPost.setTenantId(tenantId);
                insertBatch.add(userPost);
            }
        }
        if (CollUtil.isNotEmpty(insertBatch)) {
            userPostMapper.insertBatchSomeColumn(insertBatch);
        }
    }

    /**
     * 根据岗位id获取岗位下用户
     */
    public List<SysUser> getUserByPostIds(Collection<Long> postIds) {
        if (CollUtil.isEmpty(postIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getUserByPostIds(postIds);
    }

    /**
     * 根据岗位id获取岗位下用户 无租户,过滤禁用、删除用户
     */
    public List<Long> getUserByPostIdsNoTenantId(List<Long> postIds) {
        if (CollUtil.isEmpty(postIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getUserByPostIdsNoTenantId(postIds);
    }

    /**
     * 查询岗位关联的用户ids
     *
     * @param postIds 岗位ids
     * @return 用户ids
     */
    public Set<Long> getUserIdsByPostIds(Set<Long> postIds) {
        return getUserByPostIds(postIds).stream().map(SysUser::getUserId).collect(Collectors.toSet());
    }

    /**
     * 获取岗位map
     *
     * @param postIds 用户id集合
     * @return 用户信息map
     */
    public Map<Long, SysPost> getPostMapByPostIds(List<Long> postIds) {
        List<SysPost> posts = this.getPostByIds(postIds);
        return posts.stream().collect(Collectors.toMap(SysPost::getPostId, Function.identity()));
    }

    /**
     * 根据岗位id集合批量查询岗位信息
     *
     * @param postIds 岗位id集合
     * @return 岗位信息
     */
    public List<SysPost> getPostByIds(List<Long> postIds) {
        if (CollUtil.isEmpty(postIds)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<SysPost> queryWrapper = new LambdaQueryWrapper<SysPost>().in(SysPost::getPostId, postIds);
        return list(queryWrapper);
    }

    public List<SysPost> getAllPostByIds(List<Long> postIds) {
        if (CollUtil.isEmpty(postIds)) {
            return Lists.newArrayList();
        }

        return baseMapper.getAllPostByIds(postIds);
    }

    public List<Long> getPostIdByUserIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Lists.newArrayList();
        }
        return baseMapper.getPostIdByUserIds(ids);
    }

    public List<SysPost> getPostByUserIds(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getPostByUserIds(userIds);
    }

    /**
     * 根据岗位id集合批量查询岗位信息以及包含的人员信息
     *
     * @param postIdList 部门id集合
     * @return 岗位信息
     */
    public List<SysPostUserRespVo> getPostAndUserByPostIdsIgnoreOrgId(List<Long> postIdList) {
        if (CollUtil.isEmpty(postIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.getPostAndUserByPostIdsIgnoreOrgId(postIdList);
    }

    public List<PerfSchemeExamCandidate> getAllEmployeeByPostIds(List<Long> postIds) {
        if (CollUtil.isEmpty(postIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getAllEmployeeByPostIds(postIds);
    }

    List<DownListVo> getPostByDeptNoTenant(Long deptId) {
        return postDeptMapper.getPostByDeptNoTenant(deptId);
    }

    public BaseResult<List<DeptIdName>> deptFunnel(SysPostReqVo reqVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(orgId);
        }
        List<DeptIdName> deptIdNames = baseMapper.deptFunnel(reqVo);
        return BaseResult.ofSuccess(deptIdNames);
    }

    public List<SysPost> getOrgPostList() {
        return baseMapper.selectList(new LambdaQueryWrapper<>(SysPost.class).eq(SysPost::getOrgId, SecurityUtil.getUser().getOrgId()));
    }

    public List<SysPostDept> getPostDeptByOrgId(Long orgId) {
        return postDeptMapper.selectList(new LambdaQueryWrapper<>(SysPostDept.class).eq(SysPostDept::getOrgId, orgId));
    }

    public BaseResult<Page<SysPostVo>> getHrPage(SysPostReqVo reqVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(orgId);
        }
        Page<SysPostVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<SysPostVo> iPage = baseMapper.getHrPage(page, reqVo);
        List<SysPostVo> records = iPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            Set<Long> postIds = records.stream().map(SysPostVo::getPostId).collect(Collectors.toSet());
            Set<SysDept> deptList = postDeptMapper.getDeptByPostIds(postIds);
            List<SysPostDept> postDeptList = postDeptMapper.selectList(new LambdaQueryWrapper<SysPostDept>()
                    .in(SysPostDept::getPostId, postIds)
                    .eq(SysPostDept::getOrgId, orgId));
            Map<Long, List<SysPostDept>> postDeptMap =
                    postDeptList.stream().collect(Collectors.groupingBy(SysPostDept::getPostId));
            Map<Long, SysDept> deptMap = deptList.stream()
                    .collect(Collectors.toMap(SysDept::getDeptId, Function.identity(), (k1, k2) -> k1));
            if (CollUtil.isNotEmpty(postDeptMap) && CollUtil.isNotEmpty(deptMap)) {
                records.forEach(i -> {
                    List<SysDept> resultDeptList = new LinkedList<>();
                    List<SysPostDept> deptsByPostId = postDeptMap.get(i.getPostId());
                    if (CollUtil.isEmpty(deptsByPostId)) {
                        return;
                    }
                    deptsByPostId.forEach(e -> {
                        SysDept sysDept = deptMap.get(e.getDeptId());
                        // 只把非空部门加入列表，过滤null
                        if (sysDept != null) {
                            resultDeptList.add(sysDept);
                        }
                    });
                    i.setDeptList(resultDeptList);
                });
            }
        }
        return BaseResult.ofSuccess(iPage);
    }

    public BaseResult<Page<DownListVo>> funnelParentPostId(SysPostReqVo reqVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(orgId);
        }
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelParentPostId(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> funnelCreateBy(SysPostReqVo reqVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(orgId);
        }
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelCreateBy(page, reqVo));
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> batchModifyFieldCount(SysPostReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(orgId);
        }
        if (Objects.equals(reqVo.getEditType(), NumberConstants.INTEGER_TWO)) {
            reqVo.setPostIds(null);
        }
        List<Long> postIds = baseMapper.selectPostIds(reqVo);
        if (CollUtil.isEmpty(postIds)) {
            return BaseResult.ofFail(HrErrorCode.DATA_CHANGED);
        }
        if (ObjectUtil.equals(reqVo.getEditType(), NumberConstants.INTEGER_ONE)
                && !CollUtil.isEmpty(reqVo.getPostIds())
                && reqVo.getPostIds().size() != postIds.size()) {
            return BaseResult.ofFail(HrErrorCode.DATA_CHANGED);
        }
        RedisDataKeyEnum redisDataKeyEnum = RedisDataKeyEnum.HR_POST_BATCH_UPDATE;
        String key = redisDataKeyEnum.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), reqVo.getEditId());
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_POST_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(HrErrorCode.DOING_BATCH_MODIFYING);
        }
        try {
            if (RedisUtil.hasKey(key)) {
                RedisUtil.delete(key);
            }
            RedisUtil.listRightPushAll(key, postIds);
            RedisUtil.setExpireByKey(key, redisDataKeyEnum.getExpire());
            return BaseResult.ofSuccess((long) postIds.size());
        } catch (Exception e) {
            log.error("保存批量修改岗位数据到Redis失败", e);
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        } finally {
            RedisUtil.unlock(lockKey, 1);
        }
    }

    public List<SysPostEditVo> getEditDataBatch(List<SysPost> posts) {
        if (CollUtil.isEmpty(posts)) {
            return new ArrayList<>();
        }
        List<Long> postIds = posts.stream().map(SysPost::getPostId).collect(Collectors.toList());

        List<SysPostEditVo> vos = new ArrayList<>();

        Set<Long> parentIds = posts.stream().map(SysPost::getParentId).filter(id -> id != null && id != 0 && !id.equals(AdminConstants.ROOT_ID)).collect(Collectors.toSet());
        Map<Long, String> parentNameMap = new HashMap<>();
        if (CollUtil.isNotEmpty(parentIds)) {
            List<SysPost> parents = this.listByIds(parentIds);
            parentNameMap = parents.stream().collect(Collectors.toMap(SysPost::getPostId, SysPost::getPostName));
        }

        List<SysPostDept> allPostDepts = postDeptMapper.selectList(new LambdaQueryWrapper<SysPostDept>().in(SysPostDept::getPostId, postIds));
        Map<Long, String> postDeptNamesMap = new HashMap<>();
        if (CollUtil.isNotEmpty(allPostDepts)) {
            List<Long> deptIds = allPostDepts.stream().map(SysPostDept::getDeptId).distinct().collect(Collectors.toList());
            List<SysDept> depts = deptService.getEnableDeptByDeptIds(deptIds);
            Map<Long, String> deptNameMap = depts.stream().collect(Collectors.toMap(SysDept::getDeptId, SysDept::getDeptName));

            Map<Long, List<SysPostDept>> postDeptsGroup = allPostDepts.stream().collect(Collectors.groupingBy(SysPostDept::getPostId));
            for (Map.Entry<Long, List<SysPostDept>> entry : postDeptsGroup.entrySet()) {
                String names = entry.getValue().stream()
                        .map(pd -> deptNameMap.get(pd.getDeptId()))
                        .filter(Objects::nonNull)
                        .collect(Collectors.joining(","));
                postDeptNamesMap.put(entry.getKey(), names);
            }
        }

        Set<Long> seqIds = posts.stream().map(SysPost::getPostSeqId).filter(id -> id != null && id > 0).collect(Collectors.toSet());
        Map<Long, String> seqNameMap = new HashMap<>();
        if (CollUtil.isNotEmpty(seqIds)) {
            try {
                Object seqService = SpringUtil.getBean("sysPostSeqService");
                Object seqListObj = ReflectUtil.invoke(seqService, "listByIds", seqIds);
                if (seqListObj instanceof List) {
                    for (Object seq : (List<?>) seqListObj) {
                        Long seqId = (Long) ReflectUtil.invoke(seq, "getId");
                        String seqName = (String) ReflectUtil.invoke(seq, "getSeqName");
                        if (seqId != null && seqName != null) {
                            seqNameMap.put(seqId, seqName);
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to get post seq names for edit data batch", e);
            }
        }

        Set<Long> allLevelIds = new HashSet<>();
        for (SysPost post : posts) {
            if (post.getLevelRangeStartId() != null) {
                allLevelIds.add(post.getLevelRangeStartId());
            }
            if (post.getLevelRangeEndId() != null) {
                allLevelIds.add(post.getLevelRangeEndId());
            }
        }
        Map<Long, String> levelNameMap = new HashMap<>();
        if (CollUtil.isNotEmpty(allLevelIds)) {
            List<DownListVo> levelNames = baseMapper.batchGetLevelNames(new ArrayList<>(allLevelIds));
            if (CollUtil.isNotEmpty(levelNames)) {
                levelNameMap = levelNames.stream().collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (v1, v2) -> v1));
            }
        }

        for (SysPost post : posts) {
            SysPostEditVo vo = new SysPostEditVo();
            vo.setPostId(post.getPostId());
            vo.setPostName(post.getPostName());

            if (post.getParentId() != null) {
                vo.setParentPostName(parentNameMap.get(post.getParentId()));
            }
            vo.setDeptNames(postDeptNamesMap.get(post.getPostId()));

            vo.setPostSeqName(seqNameMap.get(post.getPostSeqId()));

            vo.setEnableName(EnableDisableEnum.getDesc(post.getPostStatus()));
            String levelStart = post.getLevelRangeStartId() != null ? levelNameMap.getOrDefault(post.getLevelRangeStartId(), "") : "";
            String levelEnd = post.getLevelRangeEndId() != null ? levelNameMap.getOrDefault(post.getLevelRangeEndId(), "") : "";
            if (CharSequenceUtil.isNotBlank(levelStart) || CharSequenceUtil.isNotBlank(levelEnd)) {
                vo.setLevelRange(levelStart + " - " + levelEnd);
            }
            vos.add(vo);
        }
        return vos;
    }

    @CacheEvict(cacheNames = "post", allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> modifyField(SysPostModifyFieldVo modifyFieldVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_POST_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(HrErrorCode.DOING_BATCH_MODIFYING);
        }
        RedisDataKeyEnum redisDataKeyEnum = RedisDataKeyEnum.HR_POST_BATCH_UPDATE;
        String key = redisDataKeyEnum.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), modifyFieldVo.getEditId());
        try {
            if (!RedisUtil.hasKey(key)) {
                return BaseResult.ofFail(HrErrorCode.E72409);
            }

            List<Long> postIds = new ArrayList<>();
            List<Long> element;
            while (CollUtil.isNotEmpty(element = RedisUtil.listLeftPop(key, NumberConstants.ONE_THOUSAND))) {
                postIds.addAll(element);
            }

            if (CollUtil.isEmpty(postIds)) {
                return BaseResult.ofFail(HrErrorCode.E72409);
            }

            List<SysPost> posts = listByIds(postIds);
            if (CollUtil.isEmpty(posts)) {
                return BaseResult.ofFail(HrErrorCode.E72409);
            }

            // --- 1. 获取旧数据快照 ---
            List<SysPostEditVo> oldVoList = this.getEditDataBatch(posts);
            Map<Long, SysPostEditVo> oldVoMap = oldVoList.stream().collect(Collectors.toMap(SysPostEditVo::getPostId, v -> v, (v1, v2) -> v1));

            // --- 2. 准备新名字（只需要查一次） ---
            String newSeqName = "";
            if (modifyFieldVo.getPostSeqId() != null && modifyFieldVo.getPostSeqId() > 0) {
                try {
                    Object seqService = SpringUtil.getBean("sysPostSeqService");
                    Object seq = ReflectUtil.invoke(seqService, "getById", modifyFieldVo.getPostSeqId());
                    if (seq != null) {
                        newSeqName = (String) ReflectUtil.invoke(seq, "getSeqName");
                    }
                } catch (Exception e) {
                    log.warn("Failed to get post seq name", e);
                }
            }

            String newParentName = "";
            if (modifyFieldVo.getParentId() != null && modifyFieldVo.getParentId() != 0 && !modifyFieldVo.getParentId().equals(AdminConstants.ROOT_ID)) {
                SysPost parent = baseMapper.selectById(modifyFieldVo.getParentId());
                if (parent != null) {
                    newParentName = parent.getPostName();
                }
            }

            String newDeptNames = "";
            if (CollUtil.isNotEmpty(modifyFieldVo.getDeptIds())) {
                List<SysDept> depts = deptService.getEnableDeptByDeptIds(modifyFieldVo.getDeptIds());
                if (CollUtil.isNotEmpty(depts)) {
                    newDeptNames = depts.stream().map(SysDept::getDeptName).collect(Collectors.joining(","));
                }
            }

            // --- 3. 内存中比对，组装更新和日志集合 ---
            List<SysPost> updatePostList = new ArrayList<>();
            List<HrOperationRecord> logList = new ArrayList<>();
            List<SysPostDept> newPostDepts = new ArrayList<>();

            processPostModifications(posts, modifyFieldVo, oldVoMap, new String[]{newSeqName, newParentName, newDeptNames}, updatePostList, logList, newPostDepts, user);

            // --- 4. 统一批量执行持久化 ---
            if (CollUtil.isNotEmpty(updatePostList)) {
                this.updateBatchById(updatePostList, 1000);
            }
            if (modifyFieldVo.getDeptIds() != null) {
                postDeptMapper.deletePostDept(postIds);
                if (CollUtil.isNotEmpty(newPostDepts)) {
                    postDeptMapper.insertPostDept(newPostDepts);
                }
            }
            if (CollUtil.isNotEmpty(logList)) {
                ReflectUtil.invoke(hrOperationRecordService, "insertBatch", logList);
            }
            return BaseResult.ofSuccess();
        } finally {
            RedisUtil.delete(key);
            RedisUtil.unlock(lockKey, 1);
        }
    }

    private void processPostModifications(List<SysPost> posts, SysPostModifyFieldVo modifyFieldVo, Map<Long, SysPostEditVo> oldVoMap,
                                          String[] newNames,
                                          List<SysPost> updatePostList, List<HrOperationRecord> logList, List<SysPostDept> newPostDepts, SecurityUserInfo user) {
        String newSeqName = newNames[0];
        String newParentName = newNames[1];
        String newDeptNames = newNames[2];

        for (SysPost post : posts) {
            boolean modified = false;
            StringBuilder diff = new StringBuilder();
            SysPostEditVo oldVo = oldVoMap.getOrDefault(post.getPostId(), new SysPostEditVo());

            if (modifyFieldVo.getPostSeqId() != null) {
                post.setPostSeqId(modifyFieldVo.getPostSeqId());
                modified = true;
                String oldSeqName = (oldVo.getPostSeqName() != null) ? oldVo.getPostSeqName() : "";
                if (!oldSeqName.equals(newSeqName)) {
                    diff.append("岗位序列: ").append(oldSeqName).append("\u2192").append(newSeqName).append(";");
                }
            }
            if (modifyFieldVo.getParentId() != null) {
                post.setParentId(modifyFieldVo.getParentId());
                modified = true;
                String oldParent = (oldVo.getParentPostName() != null) ? oldVo.getParentPostName() : "";
                if (!oldParent.equals(newParentName)) {
                    diff.append("上级岗位: ").append(oldParent).append("\u2192").append(newParentName).append(";");
                }
            }
            if (modifyFieldVo.getLevelRangeStart() != null || modifyFieldVo.getLevelRangeEnd() != null) {
                Set<Long> allLevelIds = new HashSet<>();
                if (post.getLevelRangeStartId() != null) {
                    allLevelIds.add(post.getLevelRangeStartId());
                }
                if (post.getLevelRangeEndId() != null) {
                    allLevelIds.add(post.getLevelRangeEndId());
                }
                Map<Long, String> levelNameMap = new HashMap<>();
                if (CollUtil.isNotEmpty(allLevelIds)) {
                    List<DownListVo> levelNames = baseMapper.batchGetLevelNames(new ArrayList<>(allLevelIds));
                    if (CollUtil.isNotEmpty(levelNames)) {
                        levelNameMap = levelNames.stream().collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (v1, v2) -> v1));
                    }
                }
                String oldStart = levelNameMap.getOrDefault(post.getLevelRangeStartId(), null);
                String oldEnd = levelNameMap.getOrDefault(post.getLevelRangeEndId(), null);

                String newStart = modifyFieldVo.getLevelRangeStart() != null ? modifyFieldVo.getLevelRangeStart() : oldStart;
                String newEnd = modifyFieldVo.getLevelRangeEnd() != null ? modifyFieldVo.getLevelRangeEnd() : oldEnd;

                if (!oldStart.equals(newStart) || !oldEnd.equals(newEnd)) {
                    String oldRange = (!oldStart.isEmpty() && !oldEnd.isEmpty()) ? oldStart + " - " + oldEnd : (oldStart + oldEnd);
                    String newRange = (!newStart.isEmpty() && !newEnd.isEmpty()) ? newStart + " - " + newEnd : (newStart + newEnd);

                    if (oldRange.isEmpty()) {
                        oldRange = "";
                    }
                    if (newRange.isEmpty()) {
                        newRange = "";
                    }

                    diff.append("职级范围: ").append(oldRange).append("\u2192").append(newRange).append(";");
                    post.setLevelRangeStartId(modifyFieldVo.getLevelRangeStartId());
                    post.setLevelRangeEndId(modifyFieldVo.getLevelRangeEndId());
                    modified = true;
                }
            }

            if (modifyFieldVo.getDeptIds() != null) {
                String oldDepts = StrUtil.isNotBlank(oldVo.getDeptNames()) ? oldVo.getDeptNames() : "";
                Set<String> oldSet = StrUtil.isNotBlank(oldVo.getDeptNames()) ? Set.of(oldVo.getDeptNames().split(",")) : Collections.emptySet();
                Set<String> newSet = StrUtil.isNotBlank(newDeptNames) && !newDeptNames.equals("") ? Set.of(newDeptNames.split(",")) : Collections.emptySet();
                if (!oldSet.equals(newSet)) {
                    diff.append("所属部门: ").append(oldDepts).append("\u2192").append(newDeptNames).append(";");
                    modified = true;
                }

                modifyFieldVo.getDeptIds().forEach(deptId -> {
                    SysPostDept pd = new SysPostDept();
                    pd.setOrgId(post.getOrgId());
                    pd.setTenantId(post.getTenantId());
                    pd.setPostId(post.getPostId());
                    pd.setDeptId(deptId);
                    newPostDepts.add(pd);
                });
            }

            if (modified) {
                post.setUpdateBy(user.getUserId());
                post.setUpdateTime(new Date());
                updatePostList.add(post);

                if (diff.length() > 0) {
                    HrOperationRecord record = new HrOperationRecord();
                    record.setModuleId(post.getPostId());
                    record.setModuleCode(post.getPostCode());
                    record.setModuleType(HrModuleTypeEnum.POST.getCode());
                    record.setOperationId(user.getUserId());
                    record.setOperationName(user.getRealName());
                    record.setTypeValue(OperateTypeEnum.EDIT.getValue());
                    record.setType(OperateTypeEnum.EDIT.getOperateType());
                    String diffStr = diff.toString();
                    if (diffStr.endsWith(";")) {
                        diffStr = diffStr.substring(0, diffStr.length() - 1);
                    }
                    record.setReason(diffStr);
                    record.setOperationTime(new Date());
                    record.setOrgId(user.getOrgId());
                    record.setTenantId(user.getTenantId());
                    record.setId(com.baomidou.mybatisplus.core.toolkit.IdWorker.getId(record));
                    logList.add(record);
                }
            }
        }
    }

    /**
     * 查询部门岗位
     *
     * @param deptIdList 部门ID集合
     * @return 岗位列表
     */
    public List<SysPost> findByDept(List<Long> deptIdList) {
        if (CollUtil.isEmpty(deptIdList)) {
            return Collections.emptyList();
        }
        return baseMapper.findByDept(deptIdList, SecurityUtil.getCurrentOrgId());
    }


    /**
     * 查询岗位下的用户
     *
     * @param postIdList 岗位ID集合
     * @return 用户列表
     */
    public List<SysUser> findUserByPost(List<Long> postIdList) {
        if (CollUtil.isEmpty(postIdList)) {
            return Collections.emptyList();
        }
        return baseMapper.findUserByPost(postIdList, SecurityUtil.getCurrentOrgId());
    }

    /**
     * 按部门+岗位查询用户（并且关系：仅返回所选部门下所选岗位的人员）。
     * 部门ID集合为空时退化为仅按岗位过滤，与 {@link #findUserByPost(List)} 行为一致。
     *
     * @param reqVo 岗位ID集合 + 可选部门ID集合
     * @return 用户列表
     */
    public List<SysUser> findUserByPostAndDept(SysPostFindUserReqVo reqVo) {
        if (reqVo == null || CollUtil.isEmpty(reqVo.getPostIdList())) {
            return Collections.emptyList();
        }
        return baseMapper.findUserByPostAndDept(reqVo, SecurityUtil.getCurrentOrgId());
    }
}

