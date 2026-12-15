package com.huake.erp.co.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoTaskTagMapper;
import com.huake.erp.co.entity.CoTaskTag;
import com.huake.erp.co.vo.req.task.CoTaskTagReferenceVo;
import com.huake.erp.co.vo.req.task.CoTaskTagSearchVo;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 任务标签信息
 *
 * @author lw
 * @since 2024-07-04
 */
@Service
public class CoTaskTagService extends ServiceImpl<CoTaskTagMapper, CoTaskTag> {

    @Resource
    private CoTaskTagReferenceService taskTagReferenceService;

    /**
     * 查询标签列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public List<CoTaskTag> getList(KeywordVo searchVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        searchVo.setOrgId(user.getOrgId());
        return baseMapper.selectTaskTagList(searchVo);
    }

    /**
     * 查询标签详情
     *
     * @param id 主键
     * @return 单条数据
     */
    public BaseResult<CoTaskTag> queryById(Long id) {
        CoTaskTag taskTag = baseMapper.selectById(id);
        if (Objects.isNull(taskTag) || !Objects.equals(taskTag.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(taskTag);
    }

    /**
     * 新增标签
     *
     * @param taskTag 实体
     * @return 新增结果
     */
    public BaseResult<CoTaskTag> insert(CoTaskTag taskTag) {
        // 校验邮箱账号是否存在
        boolean accountUnique = checkCoTaskTagUnique(taskTag);
        if (Boolean.FALSE.equals(accountUnique)) {
            return BaseResult.ofFail(CoErrorCode.TASK_TAG_EXIST);
        }
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        Long defaultOrgId = userInfo.getOrgId();
        // 查询当前组织最大排序号
        Integer maxSort = baseMapper.getMaxSort(defaultOrgId);
        if (maxSort == null) {
            maxSort = 0;
        }
        taskTag.setOrgId(defaultOrgId);
        taskTag.setEnable(NormalDeleteEnum.NORMAL.getKey());
        taskTag.setSort(maxSort + 1);
        baseMapper.insert(taskTag);
        return BaseResult.ofSuccess(taskTag);
    }


    /**
     * 校验标签是否存在
     *
     * @param taskTag 任务标签
     * @return true or false
     */
    private boolean checkCoTaskTagUnique(CoTaskTag taskTag) {
        // 校验同组织下 是否存在同名部门
        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaQueryWrapper<CoTaskTag> qw = new LambdaQueryWrapper<>();
        qw.eq(CoTaskTag::getTagName, taskTag.getTagName());
        qw.eq(CoTaskTag::getOrgId, user.getOrgId());
        qw.eq(CoTaskTag::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        if (Objects.nonNull(taskTag.getTagId())) {
            qw.ne(CoTaskTag::getTagId, taskTag.getTagId());
        }
        Long count = baseMapper.selectCount(qw);
        if (count > 0) {
            log.error("任务标签已存在" + taskTag.getTagName());
            return false;
        }
        return true;
    }


    /**
     * 编辑标签
     *
     * @param taskTag 实体
     * @return 编辑结果
     */
    public BaseResult<Integer> edit(CoTaskTag taskTag) {
        CoTaskTag tag = getById(taskTag.getTagId());
        if (Objects.isNull(tag)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 校验标签是否存在
        boolean accountUnique = checkCoTaskTagUnique(taskTag);
        if (Boolean.FALSE.equals(accountUnique)) {
            return BaseResult.ofFail(CoErrorCode.TASK_TAG_EXIST);
        }
        BeanUtil.copyProperties(taskTag, tag);
        return BaseResult.ofSuccess(baseMapper.updateById(tag));
    }

    /**
     * 删除标签
     *
     * @param ids 主键
     * @return 删除是否成功
     */
    public BaseResult<Integer> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        int deleted = baseMapper.logicBatchDelete(ids);
        if (deleted > 0) {
            Long orgId = SecurityUtil.getUser().getOrgId();
            taskTagReferenceService.deleteTagByTagIds(ids, orgId);
        }
        return BaseResult.ofSuccess(deleted);
    }

    /**
     * 查询标签分页列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public Page<CoTaskTag> getPage(CoTaskTagSearchVo searchVo) {
        int pageNum = searchVo.getPageNum();
        int pageSize = searchVo.getPageSize();
        Page<CoTaskTag> page = new Page<>(pageNum, pageSize);
        return baseMapper.getPage(page, searchVo);
    }


    /**
     * 标签启用|停用
     *
     * @param reqVo 启用禁用参数
     * @return int
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        return QuickSqlUtil.enableOrDisable(reqVo, this.baseMapper, "enable");
    }


    /**
     * 标签排序
     *
     * @param sortVo 筛选条件
     * @return 查询结果
     */
    public Boolean sort(List<CoTaskTag> sortVo) {
        if (CollUtil.isEmpty(sortVo)) {
            return false;
        }
        doSort(sortVo);
        return super.updateBatchById(sortVo);
    }


    /**
     * 对给定的SortVo列表进行排序
     *
     * @param sortVos 需要排序的SortVo列表
     */
    private void doSort(List<CoTaskTag> sortVos) {
        List<Integer> sorts = sortVos.stream().map(CoTaskTag::getSort).filter(Objects::nonNull).toList();
        // 从sortVos列表中提取出所有的sort值，并将其存储到sorts列表中
        AtomicInteger minSort = new AtomicInteger(0);
        if (CollUtil.isNotEmpty(sorts)) {
            minSort.set(CollUtil.min(sorts));
        }
        for (CoTaskTag sortVo : sortVos) {
            sortVo.setSort(minSort.get());
            minSort.getAndIncrement();
        }
    }

    public List<CoTaskTagReferenceVo> getTagByTaskIds(List<Long> taskIds) {
        return baseMapper.getTagByTaskIds(taskIds);
    }
}