package com.huake.erp.edm.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.EdmTagMapper;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.model.edm.entity.EdmTag;
import com.huake.erp.model.edm.vo.EdmTagSearchVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 邮件营销标签信息
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Service
public class EdmTagService extends ServiceImpl<EdmTagMapper, EdmTag> {

    @Resource
    private EdmMailTemplateTagService edmMailTemplateTagService;


    /**
     * 查询标签列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public List<EdmTag> getList(KeywordVo searchVo) {
        return baseMapper.selectList(new LambdaQueryWrapper<EdmTag>()
                .eq(EdmTag::getOrgId, searchVo.getOrgId())
                .eq(EdmTag::getEnable, NormalDeleteEnum.NORMAL.getKey())
                .eq(EdmTag::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .orderByAsc(EdmTag::getSort));
    }

    /**
     * 查询标签详情
     *
     * @param id 主键
     * @return 单条数据
     */
    public BaseResult<EdmTag> queryById(Long id) {
        EdmTag edmTag = baseMapper.selectById(id);
        // 标签属于其它组织时按无数据处理
        if (Objects.isNull(edmTag) || !Objects.equals(edmTag.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(edmTag);
    }

    /**
     * 新增标签
     *
     * @param edmTag 实体
     * @return 新增结果
     */
    public BaseResult<EdmTag> insert(EdmTag edmTag) {
        // 校验邮箱账号是否存在
        boolean accountUnique = checkEdmTagUnique(edmTag);
        if (Boolean.FALSE.equals(accountUnique)) {
            return BaseResult.ofFail(EdmErrorCode.EDM_TAG_EXIST);
        }
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        Long orgId = userInfo.getOrgId();
        // 查询当前组织最大排序号
        Integer maxSort = baseMapper.getMaxSort(orgId);
        if (maxSort == null) {
            maxSort = 0;
        }
        edmTag.setOrgId(orgId);
        edmTag.setEnable(NormalDeleteEnum.NORMAL.getKey());
        edmTag.setSort(maxSort + 1);
        baseMapper.insert(edmTag);
        return BaseResult.ofSuccess(edmTag);
    }


    /**
     * 校验标签是否存在
     *
     * @param edmTag 邮箱账号
     * @return true or false
     */
    private boolean checkEdmTagUnique(EdmTag edmTag) {
        // 校验同组织下 是否存在同名部门
        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaQueryWrapper<EdmTag> qw = new LambdaQueryWrapper<>();
        qw.eq(EdmTag::getTagName, edmTag.getTagName());
        qw.eq(EdmTag::getOrgId, user.getOrgId());
        qw.eq(EdmTag::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        if (Objects.nonNull(edmTag.getTagId())) {
            qw.ne(EdmTag::getTagId, edmTag.getTagId());
        }
        Long count = baseMapper.selectCount(qw);
        if (count > 0) {
            log.error("EDM标签已存在" + edmTag.getTagName());
            return false;
        }
        return true;
    }


    /**
     * 编辑标签
     *
     * @param edmTag 实体
     * @return 编辑结果
     */
    public BaseResult<Integer> edit(EdmTag edmTag) {
        EdmTag tag = getById(edmTag.getTagId());
        if (Objects.isNull(tag)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 校验标签是否存在
        boolean accountUnique = checkEdmTagUnique(edmTag);
        if (Boolean.FALSE.equals(accountUnique)) {
            return BaseResult.ofFail(EdmErrorCode.EDM_TAG_EXIST);
        }
        BeanUtil.copyProperties(edmTag, tag);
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
            edmMailTemplateTagService.deleteTagByTagIds(ids, orgId);
        }
        return BaseResult.ofSuccess(deleted);
    }

    /**
     * 查询标签分页列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public Page<EdmTag> getPage(EdmTagSearchVo searchVo) {
        int pageNum = searchVo.getPageNum();
        int pageSize = searchVo.getPageSize();
        Page<EdmTag> page = new Page<>(pageNum, pageSize);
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
    public Boolean sort(List<EdmTag> sortVo) {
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
    private void doSort(List<EdmTag> sortVos) {
        List<Integer> sorts = sortVos.stream().map(EdmTag::getSort).filter(Objects::nonNull).toList();
        // 从sortVos列表中提取出所有的sort值，并将其存储到sorts列表中
        AtomicInteger minSort = new AtomicInteger(0);
        if (CollUtil.isNotEmpty(sorts)) {
            minSort.set(CollUtil.min(sorts));
        }
        for (EdmTag sortVo : sortVos) {
            sortVo.setSort(minSort.get());
            minSort.getAndIncrement();
        }
    }


    /**
     * 复制标签到指定组织 反射调用 勿删
     *
     * @param tenantId 租户ID，用于确定标签所属的租户范围。
     * @param orgId    组织ID，指定标签将被复制到的目标组织。
     */
    @ReflectionMethod
    public void copyTag2Org(Long tenantId, Long orgId) {
        // 查询内置的标签
        List<EdmTag> edmTags = baseMapper.queryBuildInTag();
        if (CollUtil.isEmpty(edmTags)) {
            return;
        }
        // 保存
        Date date = new Date();
        for (EdmTag edmTag : edmTags) {
            edmTag.setTenantId(tenantId);
            edmTag.setOrgId(orgId);
            edmTag.setTagId(IdWorker.getId());
            edmTag.setCreateBy(CommonConstants.SYSTEM_BY);
            edmTag.setCreateTime(date);
            edmTag.setUpdateBy(CommonConstants.SYSTEM_BY);
            edmTag.setUpdateTime(date);
        }
        baseMapper.insertBatchSomeColumn(edmTags);
    }

}
